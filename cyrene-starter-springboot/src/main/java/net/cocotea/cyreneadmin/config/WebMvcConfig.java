package net.cocotea.cyreneadmin.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisx;
import cn.dev33.satoken.filter.SaServletFilter;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.support.config.FastJsonConfig;
import com.alibaba.fastjson2.support.spring6.http.converter.FastJsonHttpMessageConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.cocotea.cyreneadmin.handler.WebApiInterceptor;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import org.noear.redisx.RedisClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * <h1>Spring MVC + Sa-Token 的核心配置类</h1>
 * Spring Boot 里想调整 MVC 的行为（注册拦截器、换 JSON 序列化方式、加跨域、加参数解析器……），
 * 标准做法就是「实现 {@link WebMvcConfigurer} 接口，按需覆写其中的回调方法」。
 * 本类是项目唯一的 MVC 配置入口，只做四件事：
 * <ol>
 *     <li>{@link #fastJsonHttpMessageConverter()}：把所有接口返回值统一用 fastjson2 序列化成 JSON；</li>
 *     <li>{@link #addInterceptors(InterceptorRegistry)}：挂上「登录校验」和「请求日志」两个拦截器；</li>
 *     <li>{@link #getSaServletFilter()}：给每个响应补安全响应头；</li>
 *     <li>{@link #saTokenDaoInit()}：把登录会话存进 Redis，而不是 JVM 内存。</li>
 * </ol>
 * <p>
 * 一个容易困惑的点先说明：本类被 {@code @Configuration} 标注，Spring 会用 CGLIB 代理它，
 * 因此类内部 {@code @Bean} 方法之间互相调用（例如 {@link #configureMessageConverters} 里调
 * {@link #fastJsonHttpMessageConverter()}）返回的仍是同一个单例，不会重复创建对象。
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Slf4j
@RequiredArgsConstructor
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 全局配置（默认密码、放行路由、是否开权限缓存等），对应 yml 中的 {@code myapp.*}
     */
    private final AppSystemProp appSystemProp;

    /**
     * 自定义拦截器：打印请求日志、给在线用户续期、请求结束后异步落操作日志
     */
    private final WebApiInterceptor webApiInterceptor;

    /**
     * Redis 客户端（noear redisx 封装）。Spring 与 Solon 两个 starter 共用同一套 Redis 封装，
     * 因此两个版本的会话数据可以落在同样的 key 上、互相兼容、平滑切换。
     */
    private final RedisClient redisClient;

    /**
     * 全局 JSON 序列化器：用 fastjson2 替换 Spring MVC 默认的 Jackson
     * <p>
     * 为什么换：fastjson2 性能更好，且这里能精确控制「null 怎么输出」，
     * 让前端拿到的字段结构稳定，不用到处判断 undefined。
     * <p>
     * {@code setSupportedMediaTypes} 只声明了 {@code application/json}，
     * 也就是说这个转换器只负责 JSON 响应。本项目唯一的非 JSON 接口是头像下载
     * （{@code SysUserController#getAvatar}，直接往 {@code HttpServletResponse} 的
     * {@code OutputStream} 写字节流），它绕过了消息转换器，所以不受影响。
     *
     * @return 配好的 fastjson2 转换器
     */
    @Bean
    public FastJsonHttpMessageConverter fastJsonHttpMessageConverter() {
        FastJsonHttpMessageConverter fastConverter = new FastJsonHttpMessageConverter();
        // 只声明支持 application/json（注释里的「中文乱码」是历史原因：早期未声明 charset 时中文会乱码）
        fastConverter.setSupportedMediaTypes(List.of(MediaType.APPLICATION_JSON));
        fastConverter.setFastJsonConfig(getFastJsonConfig());
        return fastConverter;
    }

    /**
     * fastjson2 的序列化规则，逐条含义见方法内部注释
     * <p>
     * 抽成静态方法是因为它不依赖任何实例状态，便于单独调用与测试。
     *
     * @return fastjson2 配置
     */
    private static FastJsonConfig getFastJsonConfig() {
        FastJsonConfig fastJsonConfig = new FastJsonConfig();
        // 统一日期格式：LocalDateTime 输出 "2026-12-14 08:45:00"（而不是时间戳或带 T 的 ISO 格式）
        fastJsonConfig.setDateFormat(DatePattern.NORM_DATETIME_PATTERN);
        fastJsonConfig.setWriterFeatures(
                // 输出带缩进，方便开发和抓包时肉眼看；代价是响应体积略大
                JSONWriter.Feature.PrettyFormat,
                // Map 中的 null 值也输出，避免 key 直接消失导致前端取字段报错
                JSONWriter.Feature.WriteMapNullValue,
                // 值为 null 的数字输出成 0
                JSONWriter.Feature.WriteNullNumberAsZero,
                // 值为 null 的字符串输出成 ""
                JSONWriter.Feature.WriteNullStringAsEmpty,
                // BigDecimal 用普通小数输出，不用科学计数法（否则 0.00001 会变成 1E-5）
                JSONWriter.Feature.WriteBigDecimalAsPlain,
                // 大数字（超过 JS 安全整数 2^53 的 Long / BigInteger）加引号输出成字符串，避免前端精度丢失
                JSONWriter.Feature.BrowserCompatible
        );
        return fastJsonConfig;
    }

    /**
     * 把上面的转换器装进 Spring MVC 的转换器列表
     * <p>
     * <b>注意这里的副作用</b>：覆写本方法等于「接管整张转换器清单」——Spring MVC 只有在清单为空时
     * 才会去注册它自带的 String / ByteArray / Resource / Form 等默认转换器。本项目的业务接口
     * 全部返回统一响应体 {@code ApiResult}（纯 JSON），所以只留 fastjson 够用；
     * 但以后若新增「返回纯文本」或「返回文件流」的接口，需要在这里补上对应转换器，
     * 否则会报 406 Not Acceptable 或序列化失败。
     *
     * @param converters Spring MVC 传入的转换器列表，往里 add 即可
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        converters.add(fastJsonHttpMessageConverter());
    }

    /**
     * 注册拦截器，这是整个鉴权链路最关键的一环
     * <p>
     * <b>执行顺序</b>：Spring 按注册顺序调用各拦截器的 {@code preHandle}。
     * 所以第一个拦截器（登录校验）先跑，未登录的请求会立刻抛出 {@code NotLoginException}
     * 并被全局异常处理器转成统一响应；此时第二个拦截器根本不会执行，
     * 「未登录请求」自然也不会被记进操作日志、不会续期在线标记。
     *
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 【第一个】Sa-Token 拦截器：注解鉴权的总开关
        // 新手最容易踩的坑：只在 Controller 上写 @SaCheckPermission / @SaCheckRole 是不够的，
        // 必须像下面这样注册 SaInterceptor，Sa-Token 才会在每次请求时读注解并校验；
        // 不注册 = 注解完全不执行，接口等于没有鉴权。
        //   addPathPatterns("/**")       拦截所有路径
        //   excludePathPatterns(...)     放行登录、验证码、首页等无需登录的接口（读 myapp.excludes）
        //   构造参数 handle -> ...       额外的路由级校验：所有未被放行的请求都必须已登录
        registry.addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(getExcludeList());

        // 【第二个】自定义拦截器：请求日志 + 在线用户续期
        // 没有指定路径 = 默认拦截 /**（它内部对静态资源会提前 return true，不记日志）
        registry.addInterceptor(webApiInterceptor);
    }

    /**
     * 注册 [Sa-Token全局过滤器]
     * <p>
     * 与拦截器的区别：{@code Filter} 属于 Servlet 层，比 {@code Interceptor} 执行更早，
     * 连不进 DispatcherServlet 的静态资源请求它也能管到。
     * <p>
     * 这里只用它来塞安全响应头（防点击劫持、防 XSS、禁内容嗅探），不承担鉴权职责。
     * 头写在 {@code setBeforeAuth} 回调里，即「认证之前」，保证 401 这类拒绝响应也带上安全头。
     * <p>
     * 又因为它是通过 {@code @Bean} 注册的 {@code Filter}，Spring Boot 会自动把它挂到 {@code /*} 上，
     * 不需要额外写 {@code FilterRegistrationBean}。
     *
     * @return Sa-Token 的 Servlet 过滤器
     */
    @Bean
    public SaServletFilter getSaServletFilter() {
        return new SaServletFilter().setBeforeAuth(r -> SaHolder.getResponse()
                // 服务器名称
                .setServer("sa-server")
                // 是否可以在iframe显示视图： DENY=不可以 | SAMEORIGIN=同域下可以 | ALLOW-FROM uri=指定域名下可以
                .setHeader("X-Frame-Options", "SAMEORIGIN")
                // 不设置 X-XSS-Protection：该头控制的 XSS Auditor 已被 Chromium 78 / Edge 17 /
                // Safari 15.4 移除、Firefox 从未实现，MDN 已标记 Deprecated + Non-standard，
                // 且在某些页面上反而会引入 XSS 问题；OWASP 建议不设置或显式设为 0。
                // 真要防 XSS 请用 CSP（Content-Security-Policy）配合服务端输出编码。
                // 禁用浏览器内容嗅探：防止浏览器把 JSON 响应猜成 HTML 执行
                .setHeader("X-Content-Type-Options", "nosniff"));
    }

    /**
     * 获取放行路由列表（无需登录即可访问的接口）
     * <p>
     * 数据来自 yml 中一行逗号分隔的字符串，例如：
     * <pre>
     * myapp:
     *   excludes: /system/dashboard/index,/system/login,/system/captcha,/
     * </pre>
     * 这里拆成 List 并打印到启动日志，便于排查「某接口为什么能匿名访问 / 为什么访问不了」。
     * <p>
     * 提醒：末尾的 {@code /} 只放行根路径，并不等于「放行全部」；要放行全部得写 {@code /**}。
     *
     * @return 路由集合，配置为空时返回空集合
     */
    private List<String> getExcludeList() {
        String excludesStr = appSystemProp.getExcludes();
        // 必须显式判空：空串调用 split(",") 得到的是 [""] 而不是空数组，
        // 直接往下走会把一个空字符串当成「放行路径」传给 Sa-Token
        if (StrUtil.isBlank(excludesStr)) {
            log.warn("~~~~~~~~~~~ myapp.excludes 未配置，所有接口都需要登录 ~~~~~~~~~~~");
            return List.of();
        }
        // 逐个 trim 并丢弃空项，容忍「a, b,」这种多余空格和末尾逗号
        List<String> excludes = StrUtil.splitTrim(excludesStr, ',');
        log.info("~~~~~~~~~~~ 放行路由 ~~~~~~~~~~~");
        excludes.forEach(log::info);
        log.info("~~~~~~~~~~~");
        return excludes;
    }

    /**
     * 使用Redis缓存token
     * <p>
     * Sa-Token 默认把会话存在 JVM 内存里：重启丢会话、多实例不共享。
     * 换成 {@link SaTokenDaoForRedisx} 之后：
     * <ul>
     *     <li>token、Session 及各类临时数据都落到 Redis（本项目在 db 1）；</li>
     *     <li>多实例部署天然共享登录态；</li>
     *     <li>重启服务用户不掉线；</li>
     *     <li>Spring 与 Solon 两个 starter 共用同一套会话，可平滑切换实现。</li>
     * </ul>
     *
     * @return Sa-Token 的 Redis 持久层实现
     */
    @Bean
    public SaTokenDao saTokenDaoInit() {
        return new SaTokenDaoForRedisx(redisClient);
    }

}
