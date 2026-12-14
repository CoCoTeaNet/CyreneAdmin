package net.cocotea.cyreneadmin.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.cocotea.cyreneadmin.service.RedisService;
import org.noear.redisx.RedisClient;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.util.Collections;

/**
 * <h1>Redis 服务实现（基于 Solon 的 redisx 封装，底层是 Jedis）</h1>
 * <p>
 * <b>给入门同学的整体说明</b>
 * <ul>
 *     <li>{@link RedisClient} 是 redisx 提供的客户端入口，相当于「连接池管理器」。
 *     它本身不是线程安全的连接，每次操作都要用 {@code open(...)} 借一条连接，用完自动归还；</li>
 *     <li>{@code redisClient.open(session -> ...)}：借到连接后执行一段代码，<b>没有返回值</b>，
 *     适合 save / delete 这类只关心「做没做」的操作；</li>
 *     <li>{@code redisClient.openAndGet(session -> ...)}：同样借连接执行，但会<b>把 lambda 的返回值带出来</b>，
 *     适合 get / count 这类需要拿结果的操作；</li>
 *     <li>千万不要把 {@code session} 存成成员变量或跨线程传递——
 *     {@code open} 方法返回时连接就已经归还了，再使用它会报错。</li>
 * </ul>
 * <p>
 * <b>关于过期时间</b>：Redis 里的 key 可以设置 TTL（Time To Live，存活时间），到期后自动删除。
 * 本类提供的 {@code save} 有「带有效期」和「永久」两种写法，调用方按业务需要选择即可：
 * 验证码、登录密钥这类临时数据必须带 TTL，否则会一直占内存。
 *
 * @author CoCoTea
 * @since v1
 */
@Slf4j
@RequiredArgsConstructor
public class RedisServiceImpl implements RedisService {

    /**
     * redisx 的客户端入口（内部维护连接池，可被多线程共享）
     */
    private final RedisClient redisClient;

    /**
     * <h1>写入键值，并设置<b>秒级</b>过期时间</h1>
     * <p>
     * 典型用途：验证码、临时令牌、在线状态等「过几分钟就该失效」的数据。
     * {@code Math.toIntExact(seconds)} 会把 Long 精确转成 int，
     * 超过整数上限时会直接抛异常而不是悄悄截断（Redis 的过期时间单位是秒，用 int 足够）。
     *
     * @param key     键
     * @param value   值
     * @param seconds 过期时间（秒）
     */
    @Override
    public void save(String key, String value, Long seconds){
        // 链式写法：expire 设置过期时间，set 写入值，两步都在同一条借出的连接里完成
        redisClient.open(session -> session.key(key)
                .expire(Math.toIntExact(seconds))
                .set(value));
    }

    /**
     * <h1>写入键值，过期时间单位为小时</h1>
     * <p>
     * 只是对 {@link #save(String, String, Long)} 的一层单位换算封装：
     * 1 小时 = 3600 秒。抽出来是为了让调用方写 {@code saveByHours(key, v, 2)}
     * 而不是自己心算 {@code 7200}，可读性更好、也更不容易算错。
     *
     * @param key   键
     * @param value 值
     * @param hours 过期时间（小时）
     */
    @Override
    public void saveByHours(String key, String value, int hours){
        save(key, value, hours * 3600L);
    }

    /**
     * <h1>写入键值，过期时间单位为分钟</h1>
     * <p>
     * 同样是对秒版本的单位换算封装：1 分钟 = 60 秒。
     *
     * @param key     键
     * @param value   值
     * @param minutes 过期时间（分钟）
     */
    @Override
    public void saveByMinutes(String key, String value, int minutes){
        save(key, value, minutes * 60L);
    }

    /**
     * <h1>写入键值，不设置过期时间（永久有效，直到被主动删除或 Redis 被清空）</h1>
     * <p>
     * 注意：这里用的是 {@code open} 而不是 {@code openAndGet}，因为不需要返回结果。
     * 永久数据要慎用，最常见的是配置类、字典缓存这类可重建但访问频繁的数据。
     *
     * @param key   键
     * @param value 值
     */
    @Override
    public void save(String key, String value) {
        redisClient.open(session -> session.key(key).set(value));
    }

    /**
     * <h1>删除单个 key</h1>
     * <p>
     * redisx 的批量删除接口 {@code deleteKeys} 接收的是集合，
     * 所以这里用 {@code Collections.singleton(key)} 把单个 key 包成「只含一个元素的集合」。
     * 删除不存在的 key 不会报错（Redis 的 DEL 命令返回 0）。
     *
     * @param key 要删除的键
     */
    @Override
    public void delete(String key) {
        redisClient.open(session -> session.deleteKeys(Collections.singleton(key)));
    }

    /**
     * <h1>读取 key 对应的值</h1>
     * <p>
     * 用 {@code openAndGet} 把 lambda 里的 get 结果带出来。
     * key 不存在时返回 {@code null}（不是空字符串），调用方通常用 {@code StrUtil.isBlank}
     * 之类的工具同时处理 null 和空串。
     *
     * @param key 键
     * @return 值；key 不存在时返回 null
     */
    @Override
    public String get(String key) {
        return redisClient.openAndGet(session -> session.key(key).get());
    }

    /**
     * <h1>统计匹配指定模式（通配符）的 key 数量</h1>
     * <p>
     * <b>为什么不用 KEYS 命令？</b>
     * {@code KEYS pattern} 会一次性遍历整个 Redis 数据库，在 key 很多时会阻塞 Redis 主线程，
     * 期间所有其它请求都要排队，线上禁止使用。
     * 这里改用 {@code SCAN} 分批游标遍历：每次只取一小批（{@code count(200)} 是建议值），
     * 扫描期间 Redis 仍能正常响应其它命令。
     * <p>
     * <b>SCAN 的用法</b>：从游标 0（{@code SCAN_POINTER_START}）开始，
     * 每次调用返回「本批 key」和「下一次的游标」；当返回的游标回到 0 时，说明扫描完成。
     * 所以代码用 do-while 循环，直到 cursor 再次等于起始值。
     * <p>
     * 注意：SCAN 可能返回重复的 key（增量遍历的特性），统计数量时极少数情况下会有偏差，
     * 适合做监控指标、粗略清理，不适合做精确对账。
     *
     * @param pattern 匹配模式，例如 {@code "cyrene:online:*"}
     * @return 匹配到的 key 数量
     */
    @Override
    public long countKeys(String pattern) {
        return redisClient.openAndGet(session -> {
            // match(pattern)：只返回匹配模式的 key；count(200)：向 Redis 建议每批返回的数量
            ScanParams params = new ScanParams().match(pattern)
                    .count(200);
            String cursor = ScanParams.SCAN_POINTER_START;
            long count = 0;
            do {
                ScanResult<String> result = session.jedis().scan(cursor, params);
                count += result.getResult().size();
                cursor = result.getCursor();
            } while (!ScanParams.SCAN_POINTER_START.equals(cursor));
            return count;
        });
    }

    /**
     * <h1>按模式批量删除匹配的 key（同样用 SCAN 遍历，避免 KEYS 阻塞）</h1>
     * <p>
     * 流程与 {@link #countKeys(String)} 类似，区别是每扫到一批 key 就立刻删除，
     * 并把实际删除的数量累加到 {@code deleted} 返回。
     * <p>
     * 注意：遍历过程中若 key 被删除，SCAN 的「重复返回」特性一般不会导致问题
     * （重复删除同一 key 返回 0），但返回的删除数量可能大于实际删除的 key 数。
     *
     * @param pattern 匹配模式，例如 {@code "cyrene:permission:*"}
     * @return 删除的 key 数量
     */
    @Override
    public long deleteByPattern(String pattern) {
        return redisClient.openAndGet(session -> {
            ScanParams params = new ScanParams().match(pattern).count(200);
            String cursor = ScanParams.SCAN_POINTER_START;
            long deleted = 0;
            do {
                ScanResult<String> result = session.jedis().scan(cursor, params);
                if (!result.getResult().isEmpty()) {
                    // 本批有 key 才发删除命令，避免空批量请求
                    deleted += session.deleteKeys(result.getResult());
                }
                cursor = result.getCursor();
            } while (!ScanParams.SCAN_POINTER_START.equals(cursor));
            return deleted;
        });
    }

    /**
     * <h1>写入键值（与 {@link #save(String, String)} 类似，用于不带有效期的场景）</h1>
     * <p>
     * 与 {@code save} 的区别只在写法上：这里链式调用里保留了 {@code expire(0)}，
     * 表示「不额外设置过期时间」。文件末尾保留这个 {@code set} 方法，是为了区分
     * 「普通覆盖写入」与「带 TTL 的写入」两种调用意图。
     *
     * @param key   键
     * @param value 值
     */
    @Override
    public void set(String key, String value) {
        redisClient.open(session -> session.key(key).expire(0).set(value));
    }
}
