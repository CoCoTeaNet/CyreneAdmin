package net.cocotea.cyreneadmin.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;
import net.cocotea.cyreneadmin.enums.LogStatusEnum;
import net.cocotea.cyreneadmin.enums.LogTypeEnum;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 新增操作日志参数
 *
 * @author CoCoTea
 * @version 2.0.0
 */
@Data
@Accessors(chain = true)
public class SysLogAddDTO {

    /**
     * ip地址
     */
    private String ipAddress;

    /**
     * 操作人ID
     */
    private BigInteger operator;

    /**
     * 请求方式
     */
    private String requestWay;

    /**
     * 日志状态：成功 / 异常
     * <p>
     * 同样用枚举而不是 {@code Integer}：失败的取值只有 0 和 1，写死数字容易把「0 是异常、1 是成功」
     * 记反，用 {@link LogStatusEnum#ERROR} / {@link LogStatusEnum#SUCCESS} 一眼可读。
     * 写库时由 {@code SysLogServiceImpl#add} 转成 {@code sys_log.log_status} 的值。
     */
    private LogStatusEnum logStatus;

    /**
     * 日志类型：登录 / 操作
     * <p>
     * 用枚举而非 {@code Integer}，让调用方只能写 {@link LogTypeEnum#LOGIN} 这类有语义的值，
     * 传不进 {@code 3} 这种库里不存在的数字；写库时由 {@code SysLogServiceImpl#add}
     * 负责转成 {@code sys_log.log_type} 的 TINYINT 值。
     */
    private LogTypeEnum logType;

    /**
     *  接口路径
     */
    private String apiPath;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
