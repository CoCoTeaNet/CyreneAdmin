package net.cocotea.cyreneadmin.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisx;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.solon.integration.SaTokenInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.noear.solon.annotation.Bean;
import org.noear.solon.annotation.Configuration;
import org.noear.solon.annotation.Inject;
import org.sagacity.sqltoy.dao.LightDao;
import org.sagacity.sqltoy.solon.annotation.Db;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author jwss
 * @date 2022-1-17 16:12:05
 */
@Configuration
public class WebMvcConfig {
    private static final Logger logger = LoggerFactory.getLogger(WebMvcConfig.class);

    @Db
    private LightDao lightDao;

    @Bean(index = -100)  //-100，是顺序位（低值优先）
    public SaTokenInterceptor saTokenInterceptor(@Inject("${myapp.excludes}") String excludesStr) {
        SaTokenInterceptor interceptor = new SaTokenInterceptor();

        String[] excludes = excludesStr.split(",");

        logger.info("lightDao={}",lightDao);

        // 指定 [拦截路由] 与 [放行路由]
        interceptor.addInclude("/**");
        for (String url : excludes) {
            logger.info("[saTokenInterceptor]放行接口：{}", url);
            interceptor.addExclude(url);
        }

        // 认证函数: 每次请求执行
        interceptor.setAuth(req -> SaRouter.match("/**", StpUtil::checkLogin));

        // 前置函数：在每次认证函数之前执行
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
                    // 禁用浏览器内容嗅探
                    .setHeader("X-Content-Type-Options", "nosniff");
        });

        return interceptor;
    }

    /**
     * 使用Redis缓存token
     */
    @Bean
    public SaTokenDao saTokenDaoInit(@Inject("${myapp.rd1}") SaTokenDaoForRedisx saTokenDao) {
        return saTokenDao;
    }

}
