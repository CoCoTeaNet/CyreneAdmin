<template>
  <table-manage>
    <template #search>
      <el-form-item :label="t('sysLog.logId')">
        <el-input :placeholder="t('sysLog.logId')" v-model="pageParam.searchObject.id"/>
      </el-form-item>
      <el-form-item :label="t('sysLog.operator')">
        <el-input :placeholder="t('sysLog.operatorPlaceholder')" v-model="pageParam.searchObject.operator"/>
      </el-form-item>
      <el-form-item :label="t('sysLog.requestWay')">
        <el-select :placeholder="t('sysLog.requestWay')" clearable style="width: 200px"
                   v-model="pageParam.searchObject.requestWay">
          <el-option v-for="i in requestWayOptions" :key="i" :label="i" :value="i"/>
        </el-select>
      </el-form-item>
      <el-form-item :label="t('sysLog.apiPath')">
        <el-input :placeholder="t('sysLog.apiPath')" v-model="pageParam.searchObject.apiPath"/>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadTableData" :icon="Search">{{ t('common.search') }}</el-button>
        <el-button @click="onReset" :icon="Refresh">{{ t('common.reset') }}</el-button>
      </el-form-item>
    </template>

    <template #default>
      <el-table v-loading="loading" :data="pageVo.records">
        <el-table-column prop="id" :label="t('sysLog.logId')" width="200"/>
        <el-table-column prop="operator" :label="t('sysLog.operationPerson')" show-overflow-tooltip>
          <template #default="scope">
            <el-text>{{`${scope.row.username}@${scope.row.nickname}`}}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="apiPath" :label="t('sysLog.apiName')" width="250" show-overflow-tooltip/>
        <el-table-column prop="ipAddress" :label="t('sysLog.ipAddress')" show-overflow-tooltip/>
        <el-table-column prop="requestWay" :label="t('sysLog.requestWay')"/>
        <el-table-column prop="logStatus" :label="t('sysLog.operationStatus')">
          <template #default="scope">
            <el-tag :type="dictionaryStore.getTagType('log_status', scope.row.logStatus)">
              {{dictionaryStore.getLabel('log_status', scope.row.logStatus)}}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="logType" :label="t('sysLog.logType')">
          <template #default="scope">
            <el-tag :type="dictionaryStore.getTagType('log_type', scope.row.logType)">{{dictionaryStore.getLabel('log_type', scope.row.logType)}}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('sysLog.operationTime')" width="200"/>
      </el-table>
    </template>

    <template #page>
      <el-pagination background layout="total, sizes, prev, pager, next, jumper"
                     :total="pageVo.total" :page-size="pageParam.pageSize" :page-sizes=[10,20,30]
                     @current-change="onPageChange" @size-change="onSizeChange"/>
    </template>
  </table-manage>
</template>

<script setup lang="ts">
import {nextTick, onMounted, ref} from "vue";
import {reqCommonFeedback} from "@/api/ApiFeedback";
import operationLogApi from "@/api/system/sys-log-api";
import TableManage from "@/components/container/TableManage.vue";
import {Refresh, Search} from "@element-plus/icons-vue";
import {useI18n} from "vue-i18n";
import {useDictionaryStore} from "@/stores/dictionary";

const {t} = useI18n();
const dictionaryStore = useDictionaryStore();

// 分页参数
const pageParam = ref<PageParam>({pageNo: 1, pageSize: 20, searchObject: {}});
// api返回的分页数据
const pageVo = ref<PageVO>({pageNo: 1, pageSize: 20, total: 0, records: []});
// 加载进度
const loading = ref<boolean>(true);
// 请求方式下拉选项（日志记录的是 request.getMethod() 的大写值）
const requestWayOptions = ['GET', 'POST', 'PUT', 'DELETE', 'PATCH'];

// 初始化数据
onMounted(() => {
  dictionaryStore.loadCache();
  loadTableData();
});

const onReset = (): void => {
  pageParam.value.searchObject = {};
}

const loadTableData = () => {
  if (!loading.value) loading.value = true;
  let param = {
    pageNo: pageParam.value.pageNo,
    pageSize: pageParam.value.pageSize,
    sysLog: pageParam.value.searchObject
  };
  reqCommonFeedback(operationLogApi.listByPage(param), (data: any) => {
    pageVo.value = data;
  }).finally(() => {
    loading.value = false;
  });
}

const onPageChange = (currentPage: number) => {
  pageParam.value.pageNo = currentPage;
  nextTick(() => loadTableData());
}

const onSizeChange = (size: number) => {
  pageParam.value.pageSize = size;
  nextTick(() => loadTableData());
}
</script>

<style scoped></style>
