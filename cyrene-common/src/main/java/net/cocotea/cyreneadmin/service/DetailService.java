package net.cocotea.cyreneadmin.service;

/**
 * 增删改查基础服务 接口（增加详细方法）
 *
 * @param <PAGE_RESULT>  分页返回对象（如 {@code ApiPage<XxxVO>}）
 * @param <PAGE_PARAM>   分页查询参数（如 {@code XxxPageDTO}）
 * @param <ADD_PARAM>    新增参数（如 {@code XxxAddDTO}）
 * @param <UPDATE_PARAM> 更新参数（如 {@code XxxUpdateDTO}）
 * @param <DETAIL>       详情返回对象（如 {@code XxxVO}）
 * @author CoCoTea
 * @version 2.0.0
 */
public interface DetailService<PAGE_RESULT, PAGE_PARAM, ADD_PARAM, UPDATE_PARAM, DETAIL>
        extends BaseService<PAGE_RESULT, PAGE_PARAM, ADD_PARAM, UPDATE_PARAM> {

    /**
     * 获取详细
     *
     * @return 详细数据VO
     */
    DETAIL getDetail();

}
