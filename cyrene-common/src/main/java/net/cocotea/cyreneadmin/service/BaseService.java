package net.cocotea.cyreneadmin.service;

import net.cocotea.cyreneadmin.model.BusinessException;

import java.math.BigInteger;
import java.util.List;

/**
 * 增删改查基础服务 接口
 *
 * @param <PAGE_RESULT>  分页返回对象（如 {@code ApiPage<XxxVO>}）
 * @param <PAGE_PARAM>   分页查询参数（如 {@code XxxPageDTO}）
 * @param <ADD_PARAM>    新增参数（如 {@code XxxAddDTO}）
 * @param <UPDATE_PARAM> 更新参数（如 {@code XxxUpdateDTO}）
 * @author jwss
 * @date 2022-3-23 13:49:17
 */
public interface BaseService<PAGE_RESULT, PAGE_PARAM, ADD_PARAM, UPDATE_PARAM> {

    /**
     * 新增
     *
     * @param param 新增参数
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    boolean add(ADD_PARAM param) throws BusinessException;

    /**
     * 批量删除
     *
     * @param idList id集合
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    boolean deleteBatch(List<BigInteger> idList) throws BusinessException;

    /**
     * 更新信息
     *
     * @param param 更新参数
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    boolean update(UPDATE_PARAM param) throws BusinessException;

    /**
     * 分页获取
     *
     * @param param 分页查询参数
     * @return 分页返回对象
     * @throws BusinessException 业务异常
     */
    PAGE_RESULT listByPage(PAGE_PARAM param) throws BusinessException;

    /**
     * 移除单个
     *
     * @param id 主键id
     * @return 成功返回true
     * @throws BusinessException 业务异常
     */
    boolean delete(BigInteger id) throws BusinessException;
}
