package net.cocotea.cyreneadmin.model;

import cn.hutool.core.bean.BeanUtil;
import lombok.Data;
import lombok.experimental.Accessors;
import org.sagacity.sqltoy.model.Page;

import java.util.List;

/**
 * 分页返回数据模型
 * 
 * @author CoCoTea
 * @version 2.0.0
 */
@Data
@Accessors(chain = true)
public class ApiPage<T> {
    private ApiPage() {}

    /**
     * 页码
     */
    private Long pageNo;

    /**
     * 页大小
     */
    private Long pageSize;

    /**
     * 列表数据
     */
    private List<T> records;

    /**
     * 总数
     */
    private Long total;

    /**
     * 构造函数
     * @param sourcePage 源分页对象
     * @param elementType 元素类型
     */
    private ApiPage(Page<T> sourcePage, Class<T> elementType) {
        this.pageNo = sourcePage.getPageNo();
        this.pageSize = (long) sourcePage.getPageSize();
        this.total = sourcePage.getRecordCount();
        this.records = BeanUtil.copyToList(sourcePage.getRows(), elementType);
    }

    /**
     * 构造函数
     * @param sourcePage 源分页对象
     * @param rows 列表数据
     */
    private ApiPage(Page<T> sourcePage, List<T> rows) {
        this.pageNo = sourcePage.getPageNo();
        this.pageSize = (long) sourcePage.getPageSize();
        this.total = sourcePage.getRecordCount();
        this.records = rows;
    }

    /**
     * 构造函数
     * @param sourcePage 源分页对象
     */
    private ApiPage(Page<T> sourcePage) {
        this.pageNo = sourcePage.getPageNo();
        this.pageSize = (long) sourcePage.getPageSize();
        this.total = sourcePage.getRecordCount();
        this.records = sourcePage.getRows();
    }

    /**
     * 构造函数
     * @param sourcePage 源分页对象
     * @param rows 列表数据
     */
    public static <T> ApiPage<T> rest(Object sourcePage, List<T> rows) {
        @SuppressWarnings("unchecked")
        Page<T> page = (Page<T>) sourcePage;
        return new ApiPage<>(page, rows);
    }

    public static <T> ApiPage<T> rest(Page<T> sourcePage) {
        return new ApiPage<>(sourcePage);
    }

    public static <T> ApiPage<T> rest(Object sourcePage, Class<T> elementType) {
        @SuppressWarnings("unchecked")
        Page<T> page = (Page<T>) sourcePage;
        return new ApiPage<>(page, elementType);
    }

    /**
     * 单页最大条数，防止一次拉取过多数据
     */
    private static final int MAX_PAGE_SIZE = 200;

    public static <T> Page<T> create(ApiPageDTO pageDTO) {
        Page<T> page = new Page<>();
        page.setPageNo(Math.max(pageDTO.getPageNo(), 1));
        page.setPageSize(Math.min(pageDTO.getPageSize(), MAX_PAGE_SIZE));
        return page;
    }

}
