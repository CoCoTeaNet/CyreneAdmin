package net.cocotea.cyreneadmin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.tree.Tree;
import cn.hutool.core.lang.tree.TreeNode;
import cn.hutool.core.lang.tree.TreeUtil;
import lombok.RequiredArgsConstructor;
import net.cocotea.cyreneadmin.enums.IsEnum;
import net.cocotea.cyreneadmin.model.ApiPage;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryAddDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryPageDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryTreeDTO;
import net.cocotea.cyreneadmin.model.dto.SysDictionaryUpdateDTO;
import net.cocotea.cyreneadmin.model.po.SysDictionary;
import net.cocotea.cyreneadmin.model.vo.SysDictionaryVO;
import net.cocotea.cyreneadmin.service.SysDictionaryService;
import org.noear.solon.data.annotation.Tran;
import org.sagacity.sqltoy.dao.LightDao;
import org.sagacity.sqltoy.lambda.LambdaQuery;
import org.sagacity.sqltoy.lambda.LambdaUpdate;
import org.sagacity.sqltoy.model.Page;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <h1>系统字典服务实现</h1>
 * <p>
 * 入门说明：
 * <ul>
 *     <li>字典表 {@code sys_dictionary} 是一棵两级树：{@code parent_id = 0} 表示顶层“分类”，
 *         其余记录挂在某个分类节点下，表示分类下的“子项”；</li>
 *     <li>所有删除都是逻辑删除（把 {@code is_deleted} 置为 1），数据仍保留在表中，查询时统一过滤
 *         {@code is_deleted = 0}；</li>
 *     <li>数据访问统一使用 sqltoy 的 {@link LightDao}/{@link LambdaQuery}/{@link LambdaUpdate}。</li>
 * </ul>
 */
@RequiredArgsConstructor
public class SysDictionaryServiceImpl implements SysDictionaryService {

    private final LightDao lightDao;

    /**
     * <h1>新增字典节点（分类或子项）</h1>
     * <p>
     * DTO 转成实体后直接保存即可：{@code parentId}、{@code sort} 等字段未传时，
     * 由实体上的 {@code @Column(defaultValue = ...)} 和数据库列默认值兜底，业务层不再逐个判空补值。
     */
    @Override
    public boolean add(SysDictionaryAddDTO addDTO) {
        SysDictionary sysDictionary = lightDao.convertType(addDTO, SysDictionary.class);
        return lightDao.save(sysDictionary) != null;
    }

    /**
     * <h1>批量删除（逻辑删除）字典节点</h1>
     * <p>
     * 处理步骤：
     * <ol>
     *     <li>查出本次传入 id 中尚未删除的节点，作为待删子树的“根”；</li>
     *     <li>按层向下 BFS 收集所有子孙节点 id（用 Set 去重，同时防止脏数据成环导致死循环）；</li>
     *     <li>用一条 {@code UPDATE ... WHERE id IN (...)} 把所有节点统一标记为已删除。</li>
     * </ol>
     * 相比“每删一个节点查一次、更新一次”的递归写法，数据库往返次数从 O(N) 降到 O(树深度 + 1)。
     */
    @Tran
    @Transactional
    @Override
    public boolean deleteBatch(List<BigInteger> idList) {
        if (idList == null || idList.isEmpty()) {
            return false;
        }
        // 1. 查出真实存在的根节点 id（已删除的节点不参与，避免重复处理）
        Set<BigInteger> rootIds = new LinkedHashSet<>(idList);
        List<BigInteger> existingRootIds = LambdaQuery.create(SysDictionary.class)
                .bind(lightDao)
                .in(SysDictionary::getId, rootIds)
                .eq(SysDictionary::getIsDeleted, IsEnum.N.getCode())
                .findColumns(SysDictionary::getId);
        if (existingRootIds.isEmpty()) {
            return false;
        }

        // 2. 收集根节点及其所有子孙节点 id
        Set<BigInteger> allIds = new LinkedHashSet<>(existingRootIds);
        collectSubtreeIds(allIds);

        // 3. 一次 SQL 完成整棵子树的逻辑删除；只更新仍未删除的节点
        long updated = LambdaUpdate.create(SysDictionary.class).bind(lightDao)
                .set(SysDictionary::getIsDeleted, IsEnum.Y.getCode())
                .in(SysDictionary::getId, allIds)
                .eq(SysDictionary::getIsDeleted, IsEnum.N.getCode())
                .update();
        return updated > 0;
    }

    /**
     * 按层向下遍历，把 {@code allIds} 中所有节点的子孙节点 id 追加进 {@code allIds}。
     * <p>
     * 这里的 {@code allIds.add(childId)} 既是去重：如果返回值是 false，说明该节点之前已经收集过，
     * 就不会再次放入下一层查询列表，因此即使表里出现 A→B→A 这样的脏数据也不会死循环。
     */
    private void collectSubtreeIds(Set<BigInteger> allIds) {
        List<BigInteger> levelIds = new ArrayList<>(allIds);
        while (!levelIds.isEmpty()) {
            List<BigInteger> childIds = LambdaQuery.create(SysDictionary.class)
                    .bind(lightDao)
                    .in(SysDictionary::getParentId, levelIds)
                    .eq(SysDictionary::getIsDeleted, IsEnum.N.getCode())
                    .findColumns(SysDictionary::getId);
            levelIds = childIds.stream()
                    .filter(allIds::add)
                    .collect(Collectors.toList());
        }
    }

    /**
     * 修改字典节点（sqltoy 默认只更新非空字段，未传的字段保持原值）。
     */
    @Override
    public boolean update(SysDictionaryUpdateDTO param) {
        SysDictionary sysDictionary = lightDao.convertType(param, SysDictionary.class);
        Long update = lightDao.update(sysDictionary);
        return update != null && update > 0;
    }

    /**
     * 分页查询字典列表。
     * <p>
     * 说明：sqltoy 的 LambdaQuery 默认会跳过值为 null 的条件（{@code ValueFilter.NON_NULL}），
     * 所以下面的 {@code eq}/{@code like} 只有在查询字段有值时才真正拼进 SQL，无需手写一堆三元判空。
     */
    @Override
    public ApiPage<SysDictionaryVO> listByPage(SysDictionaryPageDTO dto) {
        LambdaQuery<SysDictionary> query = LambdaQuery.create(SysDictionary.class).bind(lightDao)
                // 固定只查未删除的数据
                .eq(SysDictionary::getIsDeleted, IsEnum.N.getCode());
        SysDictionaryVO condition = dto.getSysDictionary();
        if (condition != null) {
            query.eq(SysDictionary::getParentId, condition.getParentId())
                    .like(SysDictionary::getDictionaryName, condition.getDictionaryName())
                    .like(SysDictionary::getDictionaryValue, condition.getDictionaryValue())
                    .eq(SysDictionary::getEnableStatus, condition.getEnableStatus());
        }
        Page<SysDictionary> page = query
                // 先按 sort 升序，再按 id 升序，保证排序稳定
                .orderBy(true, true, SysDictionary::getSort)
                .orderBy(true, false, SysDictionary::getId)
                .findPage(ApiPage.create(dto));
        return ApiPage.rest(page, SysDictionaryVO.class);
    }

    /**
     * 查询字典树（hutool 的 Tree 结构）。
     * <p>
     * 先把符合条件的记录都查出来，再交给 {@link TreeUtil#build} 按 parentId 自动组装成树；
     * 根节点的父 id 使用 {@link SysDictionary#ROOT_PARENT_ID}（即 0）。
     */
    @Override
    public List<Tree<BigInteger>> listByTree(SysDictionaryTreeDTO dictionaryTreeDTO) {
        SysDictionaryVO query = new SysDictionaryVO()
                .setDictionaryName(dictionaryTreeDTO.getDictionaryName())
                .setEnableStatus(dictionaryTreeDTO.getEnableStatus());
        List<TreeNode<BigInteger>> nodeList = findNodeList(query);
        return TreeUtil.build(nodeList, SysDictionary.ROOT_PARENT_ID);
    }

    /**
     * 查询启用状态的字典，按“顶层分类的 dictionaryValue”分组，供前端做标签/下拉翻译。
     * <p>
     * 例如返回 {@code {"log_status": [子项1, 子项2], "log_type": [...]}}。
     */
    @Override
    public Map<String, List<SysDictionaryVO>> listForCache() {
        List<SysDictionary> all = LambdaQuery.create(SysDictionary.class).bind(lightDao)
                .eq(true, SysDictionary::getIsDeleted, IsEnum.N.getCode())
                .eq(true, SysDictionary::getEnableStatus, IsEnum.Y.getCode())
                .orderBy(true, false, SysDictionary::getSort)
                .orderBy(true, false, SysDictionary::getId)
                .find();
        // 先按 parentId 把所有子项分好组，后续拼装分类时直接取用，避免重复遍历
        Map<BigInteger, List<SysDictionary>> childrenMap = all.stream()
                .filter(d -> !d.isRoot())
                .collect(Collectors.groupingBy(SysDictionary::getParentId));

        Map<String, List<SysDictionaryVO>> result = new LinkedHashMap<>();
        for (SysDictionary category : all) {
            // 只处理顶层分类节点
            if (!category.isRoot()) {
                continue;
            }
            String key = category.getDictionaryValue();
            if (key == null || key.isBlank()) {
                continue;
            }
            List<SysDictionaryVO> items = childrenMap.getOrDefault(category.getId(), List.of())
                    .stream()
                    .map(this::toCacheItemVO)
                    .collect(Collectors.toList());
            result.put(key, items);
        }
        return result;
    }

    /**
     * 把字典实体转成缓存接口需要的精简 VO（只保留前端展示需要的字段）。
     */
    private SysDictionaryVO toCacheItemVO(SysDictionary dictionary) {
        return new SysDictionaryVO()
                .setId(dictionary.getId())
                .setParentId(dictionary.getParentId())
                .setDictionaryName(dictionary.getDictionaryName())
                .setDictionaryValue(dictionary.getDictionaryValue())
                .setNameEn(dictionary.getNameEn())
                .setTagType(dictionary.getTagType())
                .setSort(dictionary.getSort())
                .setEnableStatus(dictionary.getEnableStatus());
    }

    /**
     * 查询字典记录并转换成 hutool 的树节点集合。
     * <p>
     * 其中 {@code createBy} 存的是用户 id，这里通过 {@link LightDao#loadByIds} 一次性批量查出用户，
     * 再把节点的 createBy 替换成“账号@昵称”展示，避免循环里逐条查用户造成 N+1 查询。
     */
    private List<TreeNode<BigInteger>> findNodeList(SysDictionaryVO query) {
        List<SysDictionary> dictionaryList = LambdaQuery.create(SysDictionary.class).bind(lightDao)
                .eq(true, SysDictionary::getIsDeleted, IsEnum.N.getCode())
                // 以下条件值为 null 时会被 LambdaQuery 自动跳过
                .eq(true, SysDictionary::getEnableStatus, query.getEnableStatus())
                .like(true, SysDictionary::getDictionaryName, query.getDictionaryName())
                .eq(true, SysDictionary::getParentId, query.getParentId())
                .orderBy(true, false, SysDictionary::getSort)
                .orderBy(true, false, SysDictionary::getId)
                .find();
        Map<BigInteger, String> userMap = loadCreateByDisplayNames(dictionaryList);

        List<TreeNode<BigInteger>> nodeList = new ArrayList<>(dictionaryList.size());
        for (SysDictionary dictionary : dictionaryList) {
            Map<String, Object> extraMap = BeanUtil.beanToMap(dictionary);
            if (dictionary.getCreateBy() != null) {
                extraMap.put("createBy", userMap.get(dictionary.getCreateBy()));
            }
            // 历史脏数据 parentId 可能为 null，统一归到虚拟根节点 0，保证树能挂上
            BigInteger parentId = dictionary.getParentId() == null
                    ? SysDictionary.ROOT_PARENT_ID : dictionary.getParentId();
            TreeNode<BigInteger> node = new TreeNode<>(dictionary.getId(), parentId,
                    dictionary.getDictionaryName(), dictionary.getSort());
            node.setExtra(extraMap);
            nodeList.add(node);
        }
        return nodeList;
    }

    /**
     * <h1>批量加载创建人展示名（格式：账号@昵称）</h1>
     * 不在 Java 里查完整用户实体再拼接，而是交给数据库用表达式直接算出展示名，
     * SQL 只返回 {@code id} 和 {@code displayName} 两列（见 {@code sys_user_findDisplayNameByIds}）。
     * 会先过滤空 id 并去重；没有创建人时直接返回空 Map，避免对空集合执行 IN 查询。
     */
    private Map<BigInteger, String> loadCreateByDisplayNames(List<SysDictionary> dictionaryList) {
        Set<BigInteger> userIds = dictionaryList.stream()
                .map(SysDictionary::getCreateBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Map> rows = lightDao.find("sys_user_findDisplayNameByIds",
                Map.of("userIds", userIds), Map.class);
        return rows.stream().collect(Collectors.toMap(
                row -> Convert.toBigInteger(row.get("id")),
                row -> Objects.toString(row.get("displayName"), "")
        ));
    }

    /**
     * 删除单个字典节点：复用 {@link #deleteBatch(List)}，统一走“整棵子树一次批量逻辑删除”的逻辑，
     * 避免单独维护一份递归删除代码。
     */
    @Tran
    @Transactional
    @Override
    public boolean delete(BigInteger id) {
        if (id == null) {
            return false;
        }
        return deleteBatch(List.of(id));
    }

}
