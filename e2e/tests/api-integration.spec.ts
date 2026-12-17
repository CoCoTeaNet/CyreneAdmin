import { test, expect } from '@playwright/test';
import { apiLoginRequest } from '../utils/auth';
import { API_URL, TEST_USER } from '../utils/helpers';

test.describe('API 接口测试', () => {

  test('10.1 健康检查接口应返回 200', async ({ request }) => {
    const response = await request.get(`${API_URL}/system/dashboard/index`);
    expect(response.ok()).toBeTruthy();
  });

  test('10.2 未授权访问应返回 4001', async ({ request }) => {
    const response = await request.get(`${API_URL}/system/loginInfo`, {
      headers: { 'Authorization': '' },
    });
    const body = await response.json();
    expect(body.code).toBe(4001);
  });

  test('10.3 获取验证码接口应正常返回', async ({ request }) => {
    const response = await request.get(`${API_URL}/system/captcha?timestamp=${Date.now()}`);
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBeTruthy();
    expect(body.data.captchaId).toBeTruthy();
    expect(body.data.publicKey).toBeTruthy();
  });

  test('10.4 已授权访问 dashboard 统计应返回 200', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.get(`${API_URL}/system/dashboard/getCount`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Array.isArray(body.data)).toBeTruthy();
  });

  test('10.5 已授权访问 dashboard 系统信息应返回 200', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.get(`${API_URL}/system/dashboard/getSystemInfo`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBeTruthy();
    expect(body.data.cpuCount).toBeTruthy();
  });

  test('10.6 用户列表分页接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/user/listByPage`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { pageNo: 1, pageSize: 10, sysUser: {} },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data.records).toBeTruthy();
    expect(Array.isArray(body.data.records)).toBeTruthy();
    expect(Number(body.data.total)).toBeGreaterThan(0);
  });

  test('10.7 用户列表搜索接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/user/listByPage`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { pageNo: 1, pageSize: 10, sysUser: { username: 'admin' } },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data.records.length).toBeGreaterThan(0);
    expect(body.data.records[0].username).toBe('admin');
  });

  test('10.8 获取当前用户详情接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.get(`${API_URL}/system/user/getDetail`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBeTruthy();
    expect(body.data.username).toBe('admin');
  });

  test('10.9 角色列表分页接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/role/listByPage`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { pageNo: 1, pageSize: 10, sysRole: {} },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Array.isArray(body.data.records)).toBeTruthy();
    expect(body.data.records.length).toBeGreaterThan(0);
  });

  test('10.10 菜单树接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/menu/listByTree`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { isMenu: 1 },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Array.isArray(body.data)).toBeTruthy();
  });

  test('10.11 权限树接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/menu/listByTree`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { isMenu: 0 },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Array.isArray(body.data)).toBeTruthy();
  });

  test('10.12 字典树接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/dictionary/listByTree`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: {},
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    if (body.data) {
      expect(Array.isArray(body.data)).toBeTruthy();
    }
  });

  test('10.13 日志列表分页接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/log/listByPage`, {
      headers: {
        'Authorization': token,
        'Content-Type': 'application/json',
      },
      data: { pageNo: 1, pageSize: 10, sysLog: {} },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data.records).toBeTruthy();
    expect(Array.isArray(body.data.records)).toBeTruthy();
  });

  test('10.14 登录后访问 loginInfo 应返回用户信息', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.get(`${API_URL}/system/loginInfo`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBeTruthy();
    expect(body.data.username).toBe('admin');
  });

  test('10.15 登录后访问用户菜单应返回菜单列表', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.get(`${API_URL}/system/user/menus`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Array.isArray(body.data)).toBeTruthy();
    expect(body.data.length).toBeGreaterThan(0);
  });

  test('10.16 登出接口应正常工作', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const logoutRes = await request.post(`${API_URL}/system/logout`, {
      headers: { 'Authorization': token },
    });
    const body = await logoutRes.json();
    expect(body.code).toBe(200);
  });

  test('10.17 登出后 token 应失效', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    await request.post(`${API_URL}/system/logout`, {
      headers: { 'Authorization': token },
    });

    const response = await request.get(`${API_URL}/system/loginInfo`, {
      headers: { 'Authorization': token },
    });
    const body = await response.json();
    expect(body.code).toBe(4001);
  });

  test('10.18 字典缓存接口应返回分类子项（含码值/英文标签/颜色）', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);

    const response = await request.post(`${API_URL}/system/dictionary/cache`, {
      headers: { 'Authorization': token, 'Content-Type': 'application/json' },
      data: {},
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBeTruthy();
    // 种子分类 sex 应存在且含子项
    const sex = body.data.sex;
    expect(Array.isArray(sex)).toBeTruthy();
    expect(sex.length).toBeGreaterThan(0);
    // 子项携带字典码值、英文标签与标签颜色
    const male = sex.find((i: any) => String(i.dictionaryValue) === '1');
    expect(male).toBeTruthy();
    expect(male.dictionaryName).toBeTruthy();
    expect(male.nameEn).toBeTruthy();
    expect(male.tagType).toBeTruthy();
  });

  test('10.19 未登录访问 dashboard 统计与系统信息应返回 4001', async ({ request }) => {
    for (const path of ['/system/dashboard/getCount', '/system/dashboard/getSystemInfo']) {
      const response = await request.get(`${API_URL}${path}`, { headers: { 'Authorization': '' } });
      const body = await response.json();
      expect(body.code).toBe(4001);
    }
  });

  test('10.20 分页大小应被限制在 200 条以内', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);
    const response = await request.post(`${API_URL}/system/log/listByPage`, {
      headers: { 'Authorization': token, 'Content-Type': 'application/json' },
      data: { pageNo: 1, pageSize: 5000, sysLog: {} },
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(Number(body.data.pageSize)).toBe(200);
  });

  test('10.21 字典批量删除空集合应返回 false 而非报错', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);
    const response = await request.post(`${API_URL}/system/dictionary/deleteBatch`, {
      headers: { 'Authorization': token, 'Content-Type': 'application/json' },
      data: [],
    });
    const body = await response.json();
    expect(body.code).toBe(200);
    expect(body.data).toBe(false);
  });

  test('10.22 菜单上级不能设置为自己的子菜单', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);
    const headers = { 'Authorization': token, 'Content-Type': 'application/json' };
    const ts = Date.now();
    const parentName = `p2parent${ts}`;
    const childName = `p2child${ts}`;

    const findId = async (menuName: string) => {
      const res = await request.post(`${API_URL}/system/menu/listByPage`, {
        headers,
        data: { pageNo: 1, pageSize: 10, sysMenu: { menuName } },
      });
      const body = await res.json();
      return body.data.records.find((r: any) => r.menuName === menuName)?.id;
    };

    await request.post(`${API_URL}/system/menu/add`, {
      headers,
      data: { menuName: parentName, isMenu: '0', menuType: '0', parentId: '0' },
    });
    const parentId = await findId(parentName);
    expect(parentId).toBeTruthy();

    await request.post(`${API_URL}/system/menu/add`, {
      headers,
      data: { menuName: childName, isMenu: '0', menuType: '0', parentId: String(parentId) },
    });
    const childId = await findId(childName);
    expect(childId).toBeTruthy();

    const updateRes = await request.post(`${API_URL}/system/menu/update`, {
      headers,
      data: { id: String(parentId), menuName: parentName, isMenu: '0', menuType: '0', parentId: String(childId) },
    });
    const updateBody = await updateRes.json();
    expect(updateBody.code).not.toBe(200);
    expect(updateBody.message).toContain('子菜单');

    await request.post(`${API_URL}/system/menu/deleteBatch`, {
      headers,
      data: [childId, parentId],
    });
  });

  test('10.23 日志删除接口应已下线（日志只读）', async ({ request }) => {
    const token = await apiLoginRequest(request, TEST_USER.username, TEST_USER.password);
    const response = await request.post(`${API_URL}/system/log/deleteBatch`, {
      headers: { 'Authorization': token, 'Content-Type': 'application/json' },
      data: ['1'],
    });
    // 接口已移除：既不能返回 2xx，也不应返回 code=200 的业务成功
    expect(response.ok()).toBeFalsy();
  });
});
