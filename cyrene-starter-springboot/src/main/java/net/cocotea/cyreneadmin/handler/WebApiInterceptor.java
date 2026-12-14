package net.cocotea.cyreneadmin.handler;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.thread.ThreadUtil;
import jakarta.annotation.Nonnull;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.cocotea.cyreneadmin.model.dto.SysLogAddDTO;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import net.cocotea.cyreneadmin.service.SysLogService;
import net.cocotea.cyreneadmin.annotation.LogPersistence;
import net.cocotea.cyreneadmin.constant.RedisKeyConst;
import net.cocotea.cyreneadmin.enums.LogStatusEnum;
import net.cocotea.cyreneadmin.enums.LogTypeEnum;
import net.cocotea.cyreneadmin.model.BusinessException;
import net.cocotea.cyreneadmin.service.RedisService;
import net.cocotea.cyreneadmin.util.IpUtils;
import net.cocotea.cyreneadmin.util.LoginUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.math.BigInteger;
import java.util.regex.Pattern;

/**
 * <h1>请求日志 + 在线用户拦截器</h1>
 * <p>
 * <b>它是什么</b>：Spring MVC 的拦截器（{@link HandlerInterceptor}），由
 * {@code WebMvcConfig#addInterceptors} 注册后，每个进入 Controller 的请求都会经过它。
 * 与 Servlet 的 Filter 相比，拦截器能拿到「即将执行哪个 Controller 方法」（{@code HandlerMethod}），
 * 所以适合做「按方法上的注解决定要不要记日志」这种事。
 * <p>
 * <b>它做三件事</b>：
 * <ol>
 *     <li>打印每条请求的访问日志（谁、从哪来、访问了什么）；</li>
 *     <li>在线用户续期：已登录用户每访问一次接口，就把 Redis 里的在线标记续期 30 秒；</li>
 *     <li>请求处理结束后，把带 {@link LogPersistence} 注解的接口写一条操作日志
 *     （注意：这里只能保证「记了一条」，不等于请求在业务上成功，见 {@code afterCompletion} 的说明）。</li>
 * </ol>
 * <p>
 * <b>执行顺序</b>：在 {@code WebMvcConfig} 里它注册在 Sa-Token 拦截器<b>之后</b>，
 * 所以未登录请求会先被 Sa-Token 拦掉并抛异常，根本走不到这里——这也是为什么
 * 下面可以直接信任 {@code StpUtil.isLogin()} 的判断。
 * <p>
 * <b>三个回调的执行时机</b>（新手最容易混淆的地方）：
 * <pre>
 *   preHandle           → Controller 方法执行「之前」，返回 false 可直接中断请求
 *   （Controller 方法）   → 业务代码在这里跑
 *   postHandle          → Controller 正常返回「之后」，本类没用到
 *   afterCompletion     → 请求处理「结束」时执行：成功、抛异常、异常被 @ExceptionHandler 解析，三种情况都会走到。
 *                         它标志的是「结束了」，不是「成功了」——放清理/记录逻辑最安全，但别用它判断成败。
 * </pre>
 * Solon 版的等价实现是 {@code filter/AppFilter}（Solon 没有拦截器的同一套回调，
 * 用过滤器 + {@code ctx.mainHandler()} 达到同样效果）。
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class WebApiInterceptor implements HandlerInterceptor {

    /**
     * 请求属性名：「本次请求的日志已由全局异常处理器写入」的标记
     * <p>
     * {@code GlobalExceptionInterceptor} 写错误日志时会把它塞进 {@code request.setAttribute(...)}，
     * 本类在 {@code afterCompletion} 里读它，用来避免同一个失败请求既写「失败日志」又写「成功日志」。
     * <p>
     * 为什么用 request 属性而不是成员变量：request 对象天然是「一次请求一份」，
     * 而 Spring 的拦截器是单例，用成员变量存请求级状态会在并发下串数据。
     */
    public static final String REQUEST_LOG_SAVED_ATTR = "cyrene.request.log.saved";

    private final RedisService redisService;
    private final AppSystemProp appSystemProp;
    private final SysLogService sysLogService;

    /**
     * Controller 执行前调用：打访问日志 + 给在线用户的 Redis 标记续期
     * <p>
     * 返回值决定要不要继续往下走：
     * <ul>
     *     <li>{@code true}：放行，继续执行后续拦截器和 Controller；</li>
     *     <li>{@code false}：中断，直接返回（响应由你自己写），后面的拦截器和 Controller 都不执行。</li>
     * </ul>
     * 本方法始终返回 true，不承担「拦截」职责，只是一个「观察者」。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  即将执行的处理器。正常接口是 {@link HandlerMethod}，
     *                 静态资源等则是其它类型
     * @return 恒为 true，表示放行
     */
    @Override
    public boolean preHandle(HttpServletRequest request, @Nonnull HttpServletResponse response, @Nonnull Object handler) throws Exception {
        String requestURL = request.getRequestURL().toString();
        // 是否静态路径（/doc.html、*.js 这类），静态资源不值得续期在线状态
        boolean staticApi = isStaticApi(requestURL);
        // 打印请求内容
        // 说明：{} 是 SLF4J 的占位符，只有日志级别允许输出时才真正拼接字符串，比 "a" + b 更省性能
        log.info(
                "preHandle >>> 请求IP：{}，请求地址：{}，请求方式：{}，请求方法：{}，是否静态地址：{}",
                request.getRemoteAddr(),
                requestURL,
                request.getMethod(),
                request.getRequestURI(),
                staticApi
        );

        if (staticApi) {
            return true;
        }

        // 在线用户续期
        // 原理：Redis 里存在 ONLINE_USER_<用户id> 这个 key 就算「在线」，这里每访问一次就续期 30 秒。
        // 所以用户超过 30 秒没有任何请求，就会被判定为离线——这是「心跳式」在线统计，无需 WebSocket。
        if (StpUtil.isLogin()) {
            // 关键：必须在这里（请求线程内）先把 loginId 取出来存到局部变量，
            // 因为 Sa-Token 的登录上下文基于 ThreadLocal，异步线程里取不到值。
            // 下面这行如果挪到 ThreadUtil.execAsync 内部，会直接拿不到登录人。
            String loginId = String.valueOf(StpUtil.getLoginId());
            // 异步写 Redis：续期不是业务必需动作，没必要让用户请求等这一次 Redis 往返。
            // 注意代价：异步意味着写失败也不会回滚、不会影响本次请求，属于「尽力而为」。
            ThreadUtil.execAsync(() -> {
                String key = String.format(RedisKeyConst.ONLINE_USER, loginId);
                redisService.save(key, loginId, 30L);
            });
        }

        // 调用父接口的默认实现（返回 true）。写出来只是为了表明「我是有意放行的」
        return HandlerInterceptor.super.preHandle(request, response, handler);
    }

    /**
     * 请求处理流程结束后调用：写一条「操作日志」
     * <p>
     * <b>先纠正一个常见误解</b>：走到 {@code afterCompletion} 只说明「这个请求已经处理完毕」，
     * <b>不代表处理成功</b>；而 {@code ex == null} 也不等于成功。下面这些失败场景，
     * {@code ex} 全都是 null：
     * <ul>
     *     <li>Controller 正常返回，但 body 是业务失败，例如 {@code ApiResult.error(...)}；</li>
     *     <li>Controller 抛了异常，被 {@code GlobalExceptionInterceptor} 的 {@code @ExceptionHandler}
     *     解析成错误响应——异常被「吃掉」了，Spring 交回来的 {@code ex} 就是 null；</li>
     *     <li>Controller 里直接 {@code response.setStatus(500)} / {@code sendError(...)}，没有抛异常。</li>
     * </ul>
     * 只有「异常一路抛到 DispatcherServlet、且没有任何异常解析器处理」时，{@code ex} 才非 null。
     * <p>
     * 正因为 {@code ex} 不可靠，本项目用「{@code ex} + 异常处理器打的标记」两者配合来判断，
     * 目标只是让<b>一个请求最多留下一条日志</b>，而不是精确区分成功失败：
     * <ul>
     *     <li>{@code ex != null}：异常无人处理，失败日志已由 {@code GlobalExceptionInterceptor} 写入，这里让位；</li>
     *     <li>{@code REQUEST_LOG_SAVED_ATTR} 已存在：异常处理器已经把这次请求记为失败
     *     （它写日志前会 {@code setAttribute} 打标记），这里同样让位，否则会多出一条「成功」日志。</li>
     * </ul>
     * <p>
     * <b>已知局限</b>：若 Controller 不抛异常、而是正常返回一个业务失败的响应体，
     * 上述两个条件都不成立，本方法仍会按 {@link LogStatusEnum#SUCCESS} 记录一条。
     * 要区分这种「HTTP 成功但业务失败」，需要读 {@code response} 的状态码或解析返回值，本项目暂未处理。
     *
     * @param ex 处理器抛出的、未被任何异常解析器处理的异常；为 null 只表示「不存在这种异常」，
     *           不能推断请求成功
     */
    @Override
    public void afterCompletion(@Nonnull HttpServletRequest request, @Nonnull HttpServletResponse response, @Nonnull Object handler, Exception ex) {
        if (ex != null || request.getAttribute(REQUEST_LOG_SAVED_ATTR) != null) {
            return;
        }
        saveSystemLog(request, handler);
    }

    /**
     * 保存用户请求日志
     * <p>
     * 下面是一串「逐层过滤」，任意一层不满足就只打日志、不落库。顺序是有意安排的：
     * 先做最便宜的判断（读配置、判类型），再做需要查库/解析登录态的。
     * <p>
     * 每层的含义：
     * <ol>
     *     <li>{@code myapp.save-log} 为 false → 日志功能整体关闭，直接跳过；</li>
     *     <li>{@code handler} 不是 {@link HandlerMethod} → 这次请求没进任何 Controller
     *     （比如访问静态资源 / 404），没有「方法」可言，跳过；</li>
     *     <li>Controller 方法上没有 {@link LogPersistence} 注解 → 这个接口不要求记日志，跳过；</li>
     *     <li>注解的 {@code logType} 不是 OPERATION → 不是操作类日志，跳过；</li>
     *     <li>取不到登录人 → 匿名访问，无法归属操作人，跳过。</li>
     * </ol>
     *
     * @param request 当前请求，用于取 IP、请求方式、请求路径
     * @param handler 处理器，本方法要求它已经是 {@link HandlerMethod}
     */
    private void saveSystemLog(HttpServletRequest request, Object handler) throws BusinessException {
        // 第 1 层：全局开关。myapp.save-log=false 时不记日志（生产环境若用了外部日志平台可关掉）
        if (!appSystemProp.getSaveLog()) {
            log.warn("saveSystemLog >>>>> saveLog is not enable, myapp.save-log: false");
            return;
        }

        // 第 2 层：是不是 Controller 方法
        // instanceof 模式匹配（Java 16+）：判断类型的同时把变量声明成 HandlerMethod 的 method，
        // 省掉一行强制转换。作用是避免对静态资源等非 Controller 请求取注解。
        if (!(handler instanceof HandlerMethod method)) {
            log.warn("saveSystemLog >>>>> is not HandlerMethod");
            return;
        }

        // 第 3 层：方法上有没有 @LogPersistence
        LogPersistence logPersistence = method.getMethodAnnotation(LogPersistence.class);
        if (logPersistence == null) {
            log.debug("saveSystemLog >>>>> LogPersistence is null");
            return;
        }

        // 第 4 层：只记 OPERATION（操作）类型。登录类日志由别处写入，不在这里重复记
        if (logPersistence.logType() != LogTypeEnum.OPERATION) {
            log.warn("saveSystemLog >>>>> is not LogTypeEnum.OPERATION");
            return;
        }

        // 第 5 层：必须有登录人，否则日志表里 operator 为空、无法追责
        BigInteger loginId = LoginUtils.loginId();
        if (loginId == null) {
            log.warn("saveSystemLog >>>>> is not login");
            return;
        }

        SysLogAddDTO sysLogAddDTO = new SysLogAddDTO()
                // IpUtils 会按 x-forwarded-for → Proxy-Client-IP → remoteAddr 的顺序取，兼容 nginx 反代
                .setIpAddress(IpUtils.getIp(request))
                .setRequestWay(request.getMethod())
                .setApiPath(request.getRequestURI())
                .setLogType(logPersistence.logType().getCode())
                .setOperator(loginId)
                // 这里恒记 SUCCESS：能走到本方法，说明既没抛未处理异常、也没被全局异常处理器打标记。
                // 但「业务失败但未抛异常」的情况无法区分，详见 afterCompletion 的「已知局限」
                .setLogStatus(LogStatusEnum.SUCCESS.getCode());
        // 异步落库：写日志失败不应影响用户的正常请求
        ThreadUtil.execAsync(() -> sysLogService.add(sysLogAddDTO));
    }

    /**
     * 静态资源地址的正则，<b>预编译</b>为常量
     * <p>
     * 为什么不在方法里写 {@code Pattern.compile(...)} 或直接用 {@code ReUtil.isMatch(regexStr, url)}：
     * <ul>
     *     <li>{@code Pattern.compile} 是相对昂贵的操作（解析正则语法、构建自动机），
     *     放在方法体里等于「每个请求编译一次」——{@code isStaticApi} 在 {@code preHandle} 里，
     *     也就是每个请求都会调一次，属于热路径；</li>
     *     <li>{@link java.util.regex.Pattern} 是<b>线程安全</b>的（不可变），
     *     声明成 {@code static final} 后全局只编译一次，所有请求线程共享同一个实例。
     *     反过来 {@code Matcher} 不是线程安全的，所以每个请求由 {@link Pattern#matcher} 各自新建；</li>
     *     <li>Hutool 5.8 的 {@code ReUtil.isMatch(String, ...)} 内部虽然会用 {@code PatternPool}
     *     做一层缓存，但每次仍要拼接缓存 key（{@code StrUtil.format}）、计算 hashCode、
     *     查一次 {@code ConcurrentHashMap}，且缓存池满后会退化成每次编译。直接用常量把这层开销也省掉。</li>
     * </ul>
     * 正则逐段拆解：
     * <pre>
     * ^https?://          协议：http 或 https
     * [^/]+               主机名（不含斜杠，等价于「域名的字符范围」）
     * (:\d+)?             可选的端口，如 :9000
     * (/[^?#]*\.)         路径部分，且必须以「点」结尾；路径里不允许出现 ? 和 #
     * (html|css|js|...)$  扩展名，且必须紧贴结尾（$）
     * </pre>
     */
    private static final Pattern STATIC_API_PATTERN =
            Pattern.compile("^https?://[^/]+(:\\d+)?(/[^?#]*\\.)(html|css|js|jpg|jpeg|gif|png|svg|woff|woff2|ttf|eot)$");

    /**
     * 判断是否是静态资源地址，例如 /doc.html、/assets/index.js、/favicon.ico
     * <p>
     * 两个使用前提：
     * <ul>
     *     <li>入参必须是<b>完整绝对地址</b>（{@code request.getRequestURL()} 返回的就是绝对地址），
     *     传相对路径 {@code /doc.html} 匹配不上，因为正则要求以 {@code http://} 开头；</li>
     *     <li>{@code getRequestURL()} 不含查询串，所以 {@code ?} 不会出现，这里排除它是为了防御</li>
     * </ul>
     * 局限：只按扩展名判断，像 {@code /system/login} 这种「无扩展名的接口」不会被误判为静态资源，
     * 但反过来 {@code /api/report.html} 这样的接口会被当成静态地址而跳过在线续期。
     *
     * @param url 完整请求地址
     * @return 是静态资源返回 true
     */
    private boolean isStaticApi(String url) {
        // 预编译的正则是线程安全的，但 Matcher 不是，所以每次调用各建一个（开销极小）
        return STATIC_API_PATTERN.matcher(url).matches();
    }
}
