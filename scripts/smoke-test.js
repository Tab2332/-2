/**
 * 电脑租赁系统接口冒烟测试（需先启动后端 8080 与本地 Redis 6379）
 * 运行：node scripts/smoke-test.js
 * 说明：脚本通过 Redis 读取图形验证码答案，因此仅用于本地/测试环境。
 */
const http = require('http');
const net = require('net');

const BASE = 'http://localhost:8080';
let passed = 0;
let failed = 0;
const failures = [];

function check(cond, name, detail) {
  if (cond) {
    passed++;
    console.log('  [PASS] ' + name);
  } else {
    failed++;
    failures.push(name + (detail ? ' -> ' + JSON.stringify(detail).slice(0, 300) : ''));
    console.log('  [FAIL] ' + name + (detail ? ' -> ' + JSON.stringify(detail).slice(0, 300) : ''));
  }
}

function request(method, path, { token, body } = {}) {
  return new Promise((resolve, reject) => {
    const data = body === undefined ? null : Buffer.from(JSON.stringify(body));
    const req = http.request(BASE + path, {
      method,
      headers: {
        ...(token ? { Authorization: 'Bearer ' + token } : {}),
        ...(data ? { 'Content-Type': 'application/json', 'Content-Length': data.length } : {}),
      },
    }, (res) => {
      let raw = '';
      res.on('data', (c) => (raw += c));
      res.on('end', () => {
        try { resolve(JSON.parse(raw)); } catch (e) { reject(new Error('Bad JSON: ' + raw.slice(0, 200))); }
      });
    });
    req.on('error', reject);
    if (data) req.write(data);
    req.end();
  });
}

function redisCall(...args) {
  return new Promise((resolve, reject) => {
    const payload = `*${args.length}\r\n` + args.map(a => `$${Buffer.byteLength(String(a))}\r\n${a}\r\n`).join('');
    const socket = net.connect(6379, '127.0.0.1', () => socket.write(payload));
    let raw = '';
    const timer = setTimeout(() => { socket.destroy(); reject(new Error('redis timeout')); }, 4000);
    socket.on('data', (d) => {
      raw += d.toString('utf8');
      const lines = raw.split('\r\n');
      if (lines[0] && lines[0].startsWith('$')) {
        const len = parseInt(lines[0].slice(1), 10);
        if (len === -1) { clearTimeout(timer); socket.end(); resolve(null); }
        else if (raw.length >= lines[0].length + 2 + Buffer.byteLength(lines[1] || '') + 2) {
          clearTimeout(timer); socket.end(); resolve(lines[1]);
        }
      } else if (raw.includes('\r\n')) {
        clearTimeout(timer); socket.end();
        resolve(lines[0].startsWith(':') ? lines[0].slice(1) : lines[0]);
      }
    });
    socket.on('error', (e) => { clearTimeout(timer); reject(e); });
  });
}

function today(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}

async function login(username, password) {
  const cap = await request('GET', '/api/auth/captcha');
  const answer = await redisCall('GET', 'rental:captcha:' + cap.data.uuid);
  const res = await request('POST', '/api/auth/login', {
    body: { username, password, captchaUuid: cap.data.uuid, captchaCode: answer },
  });
  check(res.code === 200 && res.data && res.data.token, `登录 ${username}`, res);
  return res.data;
}

async function createOrder(token, computerId, days) {
  const st = await request('GET', '/api/orders/submit-token', { token });
  return request('POST', '/api/orders', {
    token,
    body: {
      computerId, days, startDate: today(0), receiverName: '测试收货人', receiverPhone: '13800138000',
      receiverAddress: '北京市海淀区测试路 1 号', remark: '接口冒烟测试', submitToken: st.data.token,
    },
  });
}

async function availableOf(computerId) {
  const res = await request('GET', '/api/computers/' + computerId);
  return res.data.availableStock;
}

async function main() {
  console.log('=== 1. 认证与验证码 ===');
  const admin = await login('admin', 'admin123');
  const zhangsan = await login('zhangsan', '123456');
  const lisi = await login('lisi', '123456');

  // 错误验证码
  const badCap = await request('POST', '/api/auth/login', {
    body: { username: 'zhangsan', password: '123456', captchaUuid: 'not-exist', captchaCode: '1' },
  });
  check(badCap.code === 400 && /验证码/.test(badCap.message), '错误验证码被拒绝', badCap);

  const profile = await request('GET', '/api/user/profile', { token: zhangsan.token });
  check(profile.code === 200 && profile.data.username === 'zhangsan' && profile.data.orderCount >= 0, '获取个人资料', profile);

  const forbidden = await request('GET', '/api/admin/users', { token: zhangsan.token });
  check(forbidden.code === 403, '普通用户访问管理接口返回 403', forbidden);

  console.log('=== 2. 公开查询与缓存 ===');
  const list = await request('GET', '/api/computers?page=1&size=12&sort=priceAsc');
  check(list.code === 200 && list.data.records.length === 12, '电脑列表分页与价格排序', list.code);
  const prices = list.data.records.map(r => r.dailyRent);
  check(prices.every((p, i) => i === 0 || p >= prices[i - 1]), '价格升序有效');
  const filtered = await request('GET', '/api/computers?keyword=RTX%204060&categoryId=2');
  check(filtered.code === 200 && filtered.data.records.length >= 2 && filtered.data.records.every(r => r.categoryId === 2), '关键词+分类筛选', filtered.data.total);
  const d4Before = await redisCall('EXISTS', 'rental:computer:detail:4');
  await request('GET', '/api/computers/4');
  const d4After = await redisCall('EXISTS', 'rental:computer:detail:4');
  check(d4Before === '1' || d4After === '1', '电脑详情写入 Redis 缓存', { d4Before, d4After });
  const hotRank = await request('GET', '/api/computers/hot-rank?limit=5');
  check(hotRank.code === 200 && hotRank.data.length === 5 && hotRank.data[0].score >= hotRank.data[4].score, 'Redis 热门排行榜有序', hotRank.data.map(r => r.score));
  const detail4 = await request('GET', '/api/computers/4', { token: zhangsan.token });
  check(detail4.code === 200 && detail4.data.favorited === true && detail4.data.reviews.length > 0, '登录用户详情返回收藏状态与评价', detail4.data && { fav: detail4.data.favorited, rv: detail4.data.reviews && detail4.data.reviews.length });

  console.log('=== 3. 管理员数据看板 ===');
  const dash = await request('GET', '/api/admin/stats/dashboard', { token: admin.token });
  check(dash.code === 200 && dash.data.overview.userCount >= 7 && dash.data.trend.length === 30 && dash.data.categoryDist.length >= 5, '看板数据完整（30 天趋势/分类分布）', dash.code);
  check(dash.data.hotRank.length > 0 && dash.data.recentOrders.length > 0, '看板包含热门排行与最新订单');
  const dashCached = await redisCall('EXISTS', 'rental:stats:dashboard');
  check(dashCached === '1', '看板数据已缓存到 Redis', dashCached);

  console.log('=== 4. 完整租赁生命周期（下单-支付-审核-续租-归还-评价）===');
  const cid = 9; // 华硕 ProArt 创16
  const avail0 = await availableOf(cid);
  const comp = (await request('GET', '/api/computers/' + cid)).data;
  const created = await createOrder(zhangsan.token, cid, 3);
  check(created.code === 200 && created.data.paymentNo, '创建订单成功', created);
  const orderId = created.data.orderId;
  const expectedTotal = Number(comp.dailyRent) * 3 + Number(comp.deposit);
  check(Number(created.data.totalAmount) === expectedTotal, `金额计算正确（${comp.dailyRent}×3 + ${comp.deposit} = ${expectedTotal}）`, created.data.totalAmount);
  check((await availableOf(cid)) === avail0 - 1, '下单后可用库存 -1');
  check(await redisCall('GET', 'rental:stock:' + cid) === String(avail0 - 1), 'Redis 库存缓存同步扣减');

  // 相同令牌重复提交
  const dup = await request('POST', '/api/orders', {
    token: zhangsan.token,
    body: { computerId: cid, days: 3, startDate: today(0), receiverName: '测试', receiverPhone: '13800138000', receiverAddress: '测试地址 1 号', submitToken: (await request('GET', '/api/orders/submit-token', { token: zhangsan.token })).data.token },
  });
  check(dup.code === 200, '新令牌可再次下单');
  const dupOrderId = dup.data && dup.data.orderId;
  if (dupOrderId) {
    await request('POST', `/api/orders/${dupOrderId}/cancel`, { token: zhangsan.token });
  }

  const pay1 = await request('POST', `/api/payments/${created.data.paymentNo}/pay`, { token: zhangsan.token, body: { payType: 'ALIPAY' } });
  check(pay1.code === 200 && pay1.data.orderStatus === 1, '模拟支付成功，订单进入待审核', pay1);
  const payAgain = await request('POST', `/api/payments/${created.data.paymentNo}/pay`, { token: zhangsan.token, body: { payType: 'ALIPAY' } });
  check(payAgain.code === 400, '重复支付被拒绝', payAgain);

  const otherView = await request('GET', '/api/orders/' + orderId, { token: lisi.token });
  check(otherView.code === 403, '其他用户无法查看该订单', otherView);

  const approve = await request('POST', `/api/admin/orders/${orderId}/approve`, { token: admin.token });
  check(approve.code === 200, '管理员审核通过', approve);
  const cancelRenting = await request('POST', `/api/orders/${orderId}/cancel`, { token: zhangsan.token });
  check(cancelRenting.code === 400, '租赁中的订单不可直接取消', cancelRenting);

  const rankAfterApprove = await request('GET', '/api/computers/hot-rank?limit=20');
  const rankItem = rankAfterApprove.data.find(r => r.computerId === cid);
  check(rankItem && rankItem.score >= 4, '审核通过后 Redis 热门榜热度 +1', rankItem && rankItem.score);

  const renew = await request('POST', `/api/orders/${orderId}/renew`, { token: zhangsan.token, body: { days: 2 } });
  check(renew.code === 200 && Number(renew.data.amount) === Number(comp.dailyRent) * 2, '申请续租生成续租支付单', renew);
  const renewPay = await request('POST', `/api/payments/${renew.data.paymentNo}/pay`, { token: zhangsan.token, body: { payType: 'WECHAT' } });
  check(renewPay.code === 200, '续租支付成功', renewPay);
  const detailAfterRenew = await request('GET', '/api/orders/' + orderId, { token: zhangsan.token });
  check(detailAfterRenew.data.endDate === renew.data.previewEndDate && detailAfterRenew.data.renewCount === 1, '续租后应还日期顺延且续租次数 +1', detailAfterRenew.data.endDate);

  const applyReturn = await request('POST', `/api/orders/${orderId}/return`, { token: zhangsan.token });
  check(applyReturn.code === 200, '用户申请归还', applyReturn);
  const settle = await request('POST', `/api/admin/orders/${orderId}/settle-return`, {
    token: admin.token, body: { damageFee: 100, inspectNote: '外壳轻微划痕，协商赔偿 100 元' },
  });
  check(settle.code === 200 && Number(settle.data.refundAmount) === Number(comp.deposit) - 100 && Number(settle.data.deductAmount) === 100, '归还结算：扣押金 100，退还其余押金', settle);
  check((await availableOf(cid)) === avail0, '归还完成后可用库存恢复');

  const review = await request('POST', `/api/orders/${orderId}/review`, { token: zhangsan.token, body: { rating: 5, content: '机器状态很好，续租和归还流程都很顺畅。' } });
  check(review.code === 200, '已完成订单发布评价', review);
  const reviewAgain = await request('POST', `/api/orders/${orderId}/review`, { token: zhangsan.token, body: { rating: 4, content: '重复评价' } });
  check(reviewAgain.code === 400, '同一订单不可重复评价', reviewAgain);
  const finalDetail = await request('GET', '/api/orders/' + orderId, { token: zhangsan.token });
  check(finalDetail.data.status === 4 && finalDetail.data.review && finalDetail.data.returnRecord && finalDetail.data.payments.length === 3, '订单详情含支付、续租、退款、归还、评价完整记录', finalDetail.data.payments && finalDetail.data.payments.length);

  console.log('=== 5. 取消 / 拒绝退款与库存回补 ===');
  const cid2 = 10;
  const avail10 = await availableOf(cid2);
  const o2 = await createOrder(lisi.token, cid2, 2);
  await request('POST', `/api/payments/${o2.data.paymentNo}/pay`, { token: lisi.token, body: { payType: 'ALIPAY' } });
  const cancel2 = await request('POST', `/api/orders/${o2.data.orderId}/cancel`, { token: lisi.token });
  check(cancel2.code === 200, '待审核订单取消成功', cancel2);
  const detail2 = await request('GET', '/api/orders/' + o2.data.orderId, { token: lisi.token });
  check(detail2.data.status === 5 && detail2.data.payments.some(p => p.bizType === 3 && Number(p.amount) === Number(detail2.data.totalAmount)), '取消后生成全额退款记录', detail2.data.status);
  check((await availableOf(cid2)) === avail10, '取消后库存回补');

  const cid3 = 11;
  const avail11 = await availableOf(cid3);
  const o3 = await createOrder(lisi.token, cid3, 2);
  await request('POST', `/api/payments/${o3.data.paymentNo}/pay`, { token: lisi.token, body: { payType: 'WECHAT' } });
  const reject = await request('POST', `/api/admin/orders/${o3.data.orderId}/reject`, { token: admin.token, body: { reason: '测试拒绝原因' } });
  check(reject.code === 200, '管理员拒绝订单', reject);
  const detail3 = await request('GET', `/api/orders/${o3.data.orderId}`, { token: lisi.token });
  check(detail3.data.status === 6 && detail3.data.payments.some(p => p.bizType === 3), '拒绝后订单状态为已拒绝并有退款', detail3.data.status);
  check((await availableOf(cid3)) === avail11, '拒绝后库存回补');

  const fav = await request('POST', '/api/user/favorites/4', { token: zhangsan.token });
  check(fav.code === 200 && fav.data.favorited === false, '取消收藏', fav);
  await request('POST', '/api/user/favorites/4', { token: zhangsan.token });

  console.log('=== 6. 客服工单 ===');
  const ticket = await request('POST', '/api/service/tickets', { token: zhangsan.token, body: { type: 1, title: '冒烟测试工单', content: '请问如何修改收货地址？' } });
  check(ticket.code === 200 && ticket.data.ticketNo, '用户创建工单', ticket);
  const tid = ticket.data.id;
  const reply1 = await request('POST', `/api/admin/tickets/${tid}/messages`, { token: admin.token, body: { content: '您好，请联系客服修改或取消后重新下单。' } });
  check(reply1.code === 200 && reply1.data.status === 1, '客服回复工单', reply1.code);
  const reply2 = await request('POST', `/api/service/tickets/${tid}/messages`, { token: zhangsan.token, body: { content: '明白了，谢谢！' } });
  check(reply2.code === 200 && reply2.data.messages.length === 3 && reply2.data.status === 0, '用户追问后工单回到待处理', reply2.data && reply2.data.status);
  const close = await request('POST', `/api/admin/tickets/${tid}/close`, { token: admin.token });
  check(close.code === 200, '关闭工单', close);

  console.log('=== 7. 并发下单防超租 ===');
  const cidC = 3; // MacBook Pro 14，库存较小
  const availC = await availableOf(cidC);
  const tokens = [];
  for (let i = 0; i < 10; i++) tokens.push((await request('GET', '/api/orders/submit-token', { token: zhangsan.token })).data.token);
  const results = await Promise.all(tokens.map((t) => request('POST', '/api/orders', {
    token: zhangsan.token,
    body: { computerId: cidC, days: 2, startDate: today(0), receiverName: '并发测试', receiverPhone: '13800138000', receiverAddress: '并发测试地址 1 号', submitToken: t },
  })));
  const success = results.filter(r => r.code === 200);
  const insufficient = results.filter(r => r.code === 400 && /库存不足|人数较多/.test(r.message));
  const availAfter = await availableOf(cidC);
  check(success.length === availC, `10 个并发请求仅 ${availC} 个成功（实际 ${success.length}）`, results.map(r => r.message));
  check(success.length + insufficient.length === 10, '其余请求均因库存不足/并发保护被拒绝（无超卖）', results.map(r => r.message));
  check(availAfter === 0 && (await redisCall('GET', 'rental:stock:' + cidC)) === '0', '并发后数据库与 Redis 可用库存均为 0', availAfter);
  for (const r of success) {
    await request('POST', `/api/orders/${r.data.orderId}/cancel`, { token: zhangsan.token });
  }
  check((await availableOf(cidC)) === availC, '取消并发测试订单后库存恢复', await availableOf(cidC));

  console.log('=== 8. 退出登录令牌失效 ===');
  const lisiLogout = await request('POST', '/api/auth/logout', { token: lisi.token });
  check(lisiLogout.code === 200, '退出登录');
  const afterLogout = await request('GET', '/api/user/profile', { token: lisi.token });
  check(afterLogout.code === 401, '退出后旧令牌立即失效（Redis 白名单已删除）', afterLogout);

  console.log('\n========================================');
  console.log(`测试完成：通过 ${passed} 项，失败 ${failed} 项`);
  if (failed > 0) {
    console.log('失败项：');
    failures.forEach(f => console.log(' - ' + f));
    process.exit(1);
  }
}

main().catch(e => { console.error('测试执行异常:', e); process.exit(2); });
