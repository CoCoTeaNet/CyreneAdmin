import {request} from '@/utils/axios-util';

const sysLogApi = {
    listByPage: listByPage
};

/**
 * 分页获取日志
 * <p>
 * 系统日志是审计数据，只提供查询：后端已移除删除接口，
 * 前端也不再提供删除入口，不要在这里补 deleteBatch。
 *
 * @param data
 */
export function listByPage(data: any) {
    return request('system/log/listByPage', data, 'POST');
}

export default sysLogApi;
