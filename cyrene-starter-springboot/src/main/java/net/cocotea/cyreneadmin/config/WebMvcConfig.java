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
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.cocotea.cyreneadmin.handler.WebApiInterceptor;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import org.noear.redisx.RedisClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

/**
 * @author CoCoTea
 * @version 2.0.0
 */
@Slf4j
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Resource
    private AppSystemProp appSystemProp;

    @Resource
    private WebApiInterceptor webApiInterceptor;

    @Autowired
    private RedisClient redisClient;

    @Bean
    public FastJsonHttpMessageConverter fastJsonHttpMessageConverter() {
        FastJsonHttpMessageConverter fastConverter = new FastJsonHttpMessageConverter();
        FastJsonConfig fastJsonConfig = getFastJsonConfig();
        // 处理中文乱码问题
        List<MediaType> fastMediaTypes = new ArrayList<>();
        fastMediaTypes.add(MediaType.APPLICATION_JSON);
        fastConverter.setSupportedMediaTypes(fastMediaTypes);
        fastConverter.setFastJsonConfig(fastJsonConfig);
        return fastConverter;
    }

    private static FastJsonConfig getFastJsonConfig() {
        FastJsonConfig fastJsonConfig = new FastJsonConfig();
        fastJsonConfig.setDateFormat(DatePattern.NORM_DATETIME_PATTERN);
        fastJsonConfig.setWriterFeatures(
                JSONWriter.Feature.PrettyFormat,
                JSONWriter.Feature.WriteMapNullValue,
                JSONWriter.Feature.WriteNullNumberAsZero,
                JSONWriter.Feature.WriteNullStringAsEmpty,
                JSONWriter.Feature.WriteBigDecimalAsPlain,
                JSONWriter.Feature.BrowserCompatible
        );
        return fastJsonConfig;
    }

    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        converters.add(fastJsonHttpMessageConverter());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册注解拦截器，并排除不需要注解鉴权的接口地址 (与登录拦截器无关)
        registry.addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(getExcludeList());
        // 自定义拦截器
        registry.addInterceptor(webApiInterceptor);
    }

    /**
     * 注册 [Sa-Token全局过滤器]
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
                // 禁用浏览器内容嗅探
                .setHeader("X-Content-Type-Options", "nosniff"));
    }

    /**
     * 获取放行路由列表
     *
     * @return 路由集合，配置为空时返回空集合
     */
    public List<String> getExcludeList() {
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
     */
    @Bean
    public SaTokenDao saTokenDaoInit() {
        return new SaTokenDaoForRedisx(redisClient);
    }

}
