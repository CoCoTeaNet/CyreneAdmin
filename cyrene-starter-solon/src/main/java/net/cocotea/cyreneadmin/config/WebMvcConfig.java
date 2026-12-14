package net.cocotea.cyreneadmin.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisx;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.solon.integration.SaTokenInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import org.noear.solon.annotation.Bean;
import org.noear.solon.annotation.Configuration;
import org.noear.solon.annotation.Inject;
import org.sagacity.sqltoy.dao.LightDao;
import org.sagacity.sqltoy.solon.annotation.Db;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Solon 版 MVC + Sa-Token 配置类
 * <p>
 * 与 Spring 版 {@code net.cocotea.cyreneadmin.config.WebMvcConfig} 是一一对应的两套实现：
 * 同样的鉴权规则、同样的放行路由、同样的安全响应头、同样的 Redis 会话存储。
 * 差异只来自框架本身的 API：
 * <ul>
 *     <li>Spring 走 {@code WebMvcConfigurer#addInterceptors}；Solon 直接在 {@link Configuration}
 *     类里用 {@code @Bean} 方法返回拦截器对象。</li>
 *     <li>Spring 用 {@code @Resource} / {@code @Autowired} 注入字段；Solon 常用
 *     {@code @Inject("${配置键}")} 在方法参数上直接取配置。</li>
 *     <li>Spring 用 {@code application.yml}；Solon 用 {@code app.yml} / {@code app-*.yml}。</li>
 * </ul>
 * <p>
 * 本类只做两件事：注册 Sa-Token 拦截器（登录校验 + 安全响应头）、把会话存进 Redis。
 *
 * @author jwss
 * @date 2022-1-17 16:12:05
 */
@Configuration
public class WebMvcConfig {
    private static final Logger logger = LoggerFactory.getLogger(WebMvcConfig.class);

    /**
     * 数据库访问对象。这里只用于启动时打印一行日志，确认 Solon 的 sqltoy 插件已完成装配
     * （踩坑时最直接的排查信号：如果启动日志里它是 null，说明 Db 插件没生效）。
     */
    @Db
    private LightDao lightDao;

    /**
     * 注册 Sa-Token 拦截器
     * <p>
     * {@code index = -100} 是执行顺序位，Solon 里**值越小越先执行**，所以这个拦截器排在
     * 自定义的 {@code AppFilter} 之前 → 未登录的请求在这里就被拦掉，
     * 不会进入业务代码、也不会被记录成一次正常操作。
     * <p>
     * 这里是新手最容易踩的坑：只在 Controller 上写 {@code @SaCheckPermission} /
     * {@code @SaCheckRole} 是不够的，必须注册本拦截器，Sa-Token 才会在每次请求时读注解并校验；
     * 不注册 = 注解完全不执行，接口等于没有鉴权。
     *
     * @param excludesStr 放行路由，形如 "/a,/b,/"，来自 {@code myapp.excludes}
     * @return 配好的 Sa-Token 拦截器
     */
    @Bean(index = -100)  //-100，是顺序位（低值优先）
    public SaTokenInterceptor saTokenInterceptor(@Inject("${myapp.excludes}") String excludesStr) {
        SaTokenInterceptor interceptor = new SaTokenInterceptor();

        logger.info("lightDao={}",lightDao);

        // 指定 [拦截路由] 与 [放行路由]
        interceptor.addInclude("/**");
        // 与 Spring 版一致：逐个 trim 并丢弃空项。
        // 直接用 excludesStr.split(",") 有两个坑：
        //   1. 配置写成 "a, b" 时第二个元素是 " b"（带前导空格），Sa-Token 匹配不上，
        //      结果就是「本该放行的接口实际没放行」；
        //   2. 配置为空串时 split 得到 [""]，会把空字符串当成一条放行路径加进去。
        if (StrUtil.isBlank(excludesStr)) {
            logger.warn("[saTokenInterceptor] myapp.excludes 未配置，所有接口都需要登录");
        } else {
            for (String url : StrUtil.splitTrim(excludesStr, ',')) {
                logger.info("[saTokenInterceptor]放行接口：{}", url);
                interceptor.addExclude(url);
            }
        }

        // 认证函数: 每次请求执行
        // match("/**", ...) 表示「命中的所有路径都执行 checkLogin」，未登录直接抛 NotLoginException，
        // 由 AppFilter 里的全局异常处理转成统一的 JSON 响应
        interceptor.setAuth(req -> SaRouter.match("/**", StpUtil::checkLogin));

        // 前置函数：在每次认证函数之前执行
        // 放在 beforeAuth 而不是 afterAuth，是为了让 401 这类被拒绝的响应也带上安全头
        interceptor.setBeforeAuth(req -> {
            // ---------- 设置一些安全响应头 ----------
            SaHolder.getResponse()
                    // 服务器名称
                    .setServer("sa-server")
                    // 是否可以在iframe显示视图： DENY=不可以 | SAMEORIGIN=同域下可以 | ALLOW-FROM uri=指定域名下可以
                    .setHeader("X-Frame-Options", "SAMEORIGIN")
                    // 不设置 X-XSS-Protection：该头控制的 XSS Auditor 已被 Chromium 78 / Edge 17 /
                    // Safari 15.4 移除、Firefox 从未实现，MDN 已标记 Deprecated + Non-standard，
                    // 且在某些页面上反而会引入 XSS 问题；OWASP 建议不设置或显式设为 0。
                    // 真要防 XSS 请用 CSP（Content-Security-Policy）配合服务端输出编码。
                    // 禁用浏览器内容嗅探：防止浏览器把 JSON 响应猜成 HTML 执行
                    .setHeader("X-Content-Type-Options", "nosniff");
        });

        return interceptor;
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
     *     <li>与 Spring 版共用同一套会话，两个 starter 可平滑切换（前提是 token-name、
     *     sa-token 配置、Redis 实例与 db 全部一致）。</li>
     * </ul>
     * <p>
     * 注意：{@code @Inject("${myapp.rd1}")} 把整个 rd1 配置块（host/port/password/db…）
     * 绑定到 {@link SaTokenDaoForRedisx} 上，Spring 版则是手动 new 并传入 {@code RedisClient}，
     * 两边的落库位置一致。
     *
     * @param saTokenDao Solon 按 {@code myapp.rd1} 配置装配好的 Redis 持久层
     * @return Sa-Token 的 Redis 持久层实现
     */
    @Bean
    public SaTokenDao saTokenDaoInit(@Inject("${myapp.rd1}") SaTokenDaoForRedisx saTokenDao) {
        return saTokenDao;
    }

}
