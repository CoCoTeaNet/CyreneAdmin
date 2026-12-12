package net.cocotea.cyreneadmin.handler;

import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.sagacity.sqltoy.model.DataAuthFilterConfig;
import org.sagacity.sqltoy.model.IgnoreCaseSet;
import org.sagacity.sqltoy.model.IgnoreKeyCaseMap;
import org.sagacity.sqltoy.plugins.IUnifyFieldsHandler;
import org.sagacity.sqltoy.utils.DateUtil;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * @date 2022-1-14 23:08:02
 * @author CoCoTea
 */
@Slf4j
public class SqlToyUnifyFieldsHandler implements IUnifyFieldsHandler {

    private String getLoginId() {
        String loginId;
        try {
            loginId  = (String) StpUtil.getLoginId();
        } catch (Exception e) {
            log.info("warning!func[getLoginId],add this item not login.");
            loginId = "";
        }
        return loginId;
    }

    @Override
    public Map<String, Object> createUnifyFields() {
        LocalDateTime nowTime = DateUtil.getDateTime();
        String loginId = getLoginId();
        Map<String, Object> map = new HashMap<>(Character.OTHER_LETTER);
        map.put("createBy", loginId);
        map.put("createTime", nowTime);
        map.put("updateBy", loginId);
        map.put("updateTime", nowTime);
        map.put("deleteStatus", Character.UPPERCASE_LETTER);
        map.put("sort", Character.UPPERCASE_LETTER);
        return map;
    }

    @Override
    public Map<String, Object> updateUnifyFields() {
        LocalDateTime nowTime = DateUtil.getDateTime();
        String loginId = getLoginId();
        Map<String, Object> map = new HashMap<>(Character.TITLECASE_LETTER);
        map.put("updateBy", loginId);
        map.put("updateTime", nowTime);
        return map;
    }

    @Override
    public IgnoreCaseSet forceUpdateFields() {
        return IUnifyFieldsHandler.super.forceUpdateFields();
    }

    @Override
    public IgnoreKeyCaseMap<String, DataAuthFilterConfig> dataAuthFilters() {
        return IUnifyFieldsHandler.super.dataAuthFilters();
    }
}
