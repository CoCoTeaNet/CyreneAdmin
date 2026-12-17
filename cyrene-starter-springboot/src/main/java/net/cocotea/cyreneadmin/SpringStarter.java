package net.cocotea.cyreneadmin;

import lombok.extern.slf4j.Slf4j;
import net.cocotea.cyreneadmin.constant.GlobalConst;
import net.cocotea.cyreneadmin.properties.AppSystemProp;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@Slf4j
@SpringBootApplication
public class SpringStarter {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SpringStarter.class, args);
        AppSystemProp appSystemProp = (AppSystemProp) context.getBean("appSystemProp");
        log.info("权限缓存状态：{}", appSystemProp.getPermissionCache());
        GlobalConst.START_TIME = System.currentTimeMillis();
    }

}
