package net.cocotea.cyreneadmin.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.hutool.core.lang.tree.Tree;
import cn.hutool.core.lang.tree.TreeNode;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryTreeDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryUpdateDTO;
import net.cocotea.cyreneadmin.model.vo.SysDictionaryVO;
import net.cocotea.cyreneadmin.service.SysDictionaryService;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.annotation.LogPersistence;
import net.cocotea.cyreneadmin.model.ApiResult;
import net.cocotea.cyreneadmin.model.BusinessException;
import org.noear.solon.annotation.*;
import org.noear.solon.validation.annotation.Valid;
import org.noear.solon.validation.annotation.Validated;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

/**
 * 系统字典管理接口
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Controller
@Mapping("/system/dictionary")
@Valid
public class SysDictionaryController {
    @Inject
    private SysDictionaryService sysDictionaryService;

    /**
     * 新增字典
     *
     * @param dictionaryAddDTO {@link SysDictionaryAddDTO}
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    @LogPersistence
    @Mapping("/add")
    @Post
    @SaCheckPermission("system:dictionary:add")
    public ApiResult<Boolean> add(@Validated @Body SysDictionaryAddDTO dictionaryAddDTO) throws BusinessException {
        boolean b = sysDictionaryService.add(dictionaryAddDTO);
        return ApiResult.ok(b);
    }

    /**
     * 批量删除
     *
     * @param list 字典主键ID集合
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    @LogPersistence
    @Mapping("/deleteBatch")
    @Post
    @SaCheckPermission("system:dictionary:delete")
    public ApiResult<Boolean> deleteBatch(@Validated @Body List<BigInteger> list) throws BusinessException {
        boolean b = sysDictionaryService.deleteBatch(list);
        return ApiResult.ok(b);
    }

    /**
     * 更新字典信息
     *
     * @param param {@link SysDictionaryUpdateDTO}
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    @LogPersistence
    @Mapping("/update")
    @Post
    @SaCheckPermission("system:dictionary:update")
    public ApiResult<Boolean> update(@Validated @Body SysDictionaryUpdateDTO param) throws BusinessException {
        boolean b = sysDictionaryService.update(param);
        return ApiResult.ok(b);
    }

    /**
     * 分页获取字典树形列表
     *
     * @param dictionaryPageDTO {@link SysDictionaryPageDTO}
     * @return {@link SysDictionaryVO}
     */
    @Mapping("/listByTree")
    @Post
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    public ApiResult<List<Tree<BigInteger>>> listByTree(@Validated @Body SysDictionaryTreeDTO dictionaryPageDTO) {
        return ApiResult.ok(sysDictionaryService.listByTree(dictionaryPageDTO));
    }

    /**
     * 分页查询字典
     *
     * @param pageDTO {@link SysDictionaryPageDTO}
     * @return 分页结果
     */
    @Mapping("/listByPage")
    @Post
    @SaCheckRole(value = {"role:super:admin", "role:simple:admin"}, mode = SaMode.OR)
    public ApiResult<ApiPage<SysDictionaryVO>> listByPage(@Validated @Body SysDictionaryPageDTO pageDTO) {
        return ApiResult.ok(sysDictionaryService.listByPage(pageDTO));
    }

    /**
     * 获取启用字典缓存，按分类查找键分组，供前端展示列表显示值
     *
     * @return key=分类查找键，value=子项列表
     */
    @Mapping("/cache")
    @Post
    @SaCheckLogin
    public ApiResult<Map<String, List<SysDictionaryVO>>> cache() {
        return ApiResult.ok(sysDictionaryService.listForCache());
    }
}
