/* ==================== MallOrder 前端应用 ==================== */
const { createApp, ref, reactive, computed, onMounted, watch } = Vue;
const { createRouter, createWebHashHistory } = VueRouter;
const { ElMessage, ElMessageBox } = ElementPlus;

// ==================== API 配置 ====================
const API_BASE = '/api';
const api = axios.create({ baseURL: API_BASE, timeout: 10000 });

// 请求拦截器 - 自动附加Token
api.interceptors.request.use(config => {
    const token = localStorage.getItem('accessToken');
    if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
});

// 响应拦截器
api.interceptors.response.use(
    res => res.data,
    err => {
        const msg = err.response?.data?.message || '请求失败';
        if (err.response?.status === 401) {
            localStorage.removeItem('accessToken');
            localStorage.removeItem('user');
            window.location.hash = '#/login';
            ElMessage.error('登录已过期，请重新登录');
        } else {
            ElMessage.error(msg);
        }
        return Promise.reject(err);
    }
);

// ==================== 工具函数 ====================
const productEmojis = ['📱', '💻', '🎧', '🖥️', '⌚', '📷', '🎮', '🔊'];
const getProductEmoji = (id) => productEmojis[(id - 1) % productEmojis.length];
const formatPrice = (p) => p ? Number(p).toFixed(2) : '0.00';

const orderStatusMap = {
    0: { text: '待支付', type: 'warning' },
    1: { text: '已支付', type: 'success' },
    2: { text: '已发货', type: 'primary' },
    3: { text: '已收货', type: 'success' },
    4: { text: '已完成', type: 'info' },
    5: { text: '已取消', type: 'danger' },
    6: { text: '退款中', type: 'warning' },
    7: { text: '已退款', type: 'info' },
};

// ==================== 页面组件 ====================

// ---------- 首页 ----------
const HomePage = {
    template: `
    <div class="home-page">
        <div class="hero-section">
            <div class="hero-content">
                <h1 class="hero-title">高并发电商订单系统</h1>
                <p class="hero-subtitle">
                    基于 Spring Boot 3 + Redis + RabbitMQ 构建，采用三重防超卖机制、<br>
                    分布式锁、延迟队列自动关单、JWT双Token认证等企业级技术方案
                </p>
                <div class="hero-stats">
                    <div class="stat-item">
                        <div class="stat-number">{{ productCount }}</div>
                        <div class="stat-label">商品数量</div>
                    </div>
                    <div class="stat-item">
                        <div class="stat-number">3重</div>
                        <div class="stat-label">防超卖保障</div>
                    </div>
                    <div class="stat-item">
                        <div class="stat-number">30min</div>
                        <div class="stat-label">自动关单</div>
                    </div>
                    <div class="stat-item">
                        <div class="stat-number">JWT</div>
                        <div class="stat-label">双Token认证</div>
                    </div>
                </div>
            </div>
        </div>

        <div class="feature-grid">
            <div class="feature-card">
                <div class="feature-icon purple">🔒</div>
                <div class="feature-title">三重防超卖</div>
                <div class="feature-desc">Redis Lua预减 → Redisson分布式锁 → DB乐观锁，三层保障</div>
            </div>
            <div class="feature-card">
                <div class="feature-icon blue">⏰</div>
                <div class="feature-title">延迟队列关单</div>
                <div class="feature-desc">RabbitMQ TTL + 死信交换机，30分钟超时自动取消</div>
            </div>
            <div class="feature-card">
                <div class="feature-icon green">⚡</div>
                <div class="feature-title">秒杀抢购</div>
                <div class="feature-desc">库存预热、Lua原子扣减、分布式锁串行化</div>
            </div>
            <div class="feature-card">
                <div class="feature-icon orange">🛡️</div>
                <div class="feature-title">幂等性设计</div>
                <div class="feature-desc">Token机制防止订单重复提交，接口滑动窗口限流</div>
            </div>
        </div>

        <h2 class="section-title">热门商品</h2>
        <p class="section-subtitle">精选好物，品质保证</p>
        <div class="product-grid">
            <div v-for="p in products" :key="p.id" class="product-card" @click="$router.push('/product/' + p.id)">
                <div class="product-img">{{ getEmoji(p.id) }}</div>
                <div class="product-info">
                    <div class="product-name">{{ p.name }}</div>
                    <div class="product-price-row">
                        <span class="product-price">{{ formatPrice(p.price) }}</span>
                        <span class="product-original-price" v-if="p.originalPrice">¥{{ formatPrice(p.originalPrice) }}</span>
                    </div>
                    <div class="product-meta">
                        <span>库存 {{ p.stock }}</span>
                        <span>已售 {{ p.sales || 0 }}</span>
                    </div>
                </div>
            </div>
        </div>
    </div>
    `,
    setup() {
        const products = ref([]);
        const productCount = ref(0);
        onMounted(async () => {
            try {
                const res = await api.get('/product/list', { params: { page: 1, size: 8 } });
                if (res.code === 200) {
                    products.value = res.data.records || [];
                    productCount.value = res.data.total || 0;
                }
            } catch (e) { console.error(e); }
        });
        return { products, productCount, getEmoji: getProductEmoji, formatPrice };
    }
};

// ---------- 商品列表 ----------
const ProductListPage = {
    template: `
    <div>
        <el-breadcrumb class="page-breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>商品中心</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="search-bar">
            <el-input v-model="keyword" placeholder="搜索商品名称..." clearable style="flex:1" size="large"
                @keyup.enter="search" prefix-icon="Search">
            </el-input>
            <el-select v-model="categoryId" placeholder="全部分类" clearable style="width:180px" size="large">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-button type="primary" size="large" @click="search">搜索</el-button>
        </div>
        <div v-loading="loading">
            <div class="product-grid" v-if="products.length">
                <div v-for="p in products" :key="p.id" class="product-card" @click="$router.push('/product/' + p.id)">
                    <div class="product-img">{{ getEmoji(p.id) }}</div>
                    <div class="product-info">
                        <div class="product-name">{{ p.name }}</div>
                        <div class="product-price-row">
                            <span class="product-price">{{ formatPrice(p.price) }}</span>
                            <span class="product-original-price" v-if="p.originalPrice">¥{{ formatPrice(p.originalPrice) }}</span>
                        </div>
                        <div class="product-meta">
                            <span>库存 {{ p.stock }}</span>
                            <span>已售 {{ p.sales || 0 }}</span>
                        </div>
                    </div>
                </div>
            </div>
            <div v-else class="empty-state">
                <div class="empty-icon">🔍</div>
                <div class="empty-text">没有找到相关商品</div>
            </div>
        </div>
        <div class="pagination-wrap" v-if="total > pageSize">
            <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize"
                v-model:current-page="page" @current-change="loadProducts" />
        </div>
    </div>
    `,
    setup() {
        const products = ref([]);
        const categories = ref([]);
        const keyword = ref('');
        const categoryId = ref('');
        const page = ref(1);
        const pageSize = 12;
        const total = ref(0);
        const loading = ref(false);

        const loadProducts = async () => {
            loading.value = true;
            try {
                const params = { page: page.value, size: pageSize };
                if (keyword.value) params.keyword = keyword.value;
                if (categoryId.value) params.categoryId = categoryId.value;
                const res = await api.get('/product/list', { params });
                if (res.code === 200) {
                    products.value = res.data.records || [];
                    total.value = res.data.total || 0;
                }
            } catch (e) { console.error(e); }
            loading.value = false;
        };

        const search = () => { page.value = 1; loadProducts(); };
        onMounted(loadProducts);
        return { products, categories, keyword, categoryId, page, pageSize, total, loading, search, loadProducts, getEmoji: getProductEmoji, formatPrice };
    }
};

// ---------- 商品详情 ----------
const ProductDetailPage = {
    template: `
    <div v-loading="loading">
        <el-breadcrumb class="page-breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item :to="{ path: '/products' }">商品中心</el-breadcrumb-item>
            <el-breadcrumb-item>商品详情</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="detail-container" v-if="product">
            <div class="detail-image">{{ getEmoji(product.id) }}</div>
            <div class="detail-right">
                <h1 class="detail-title">{{ product.name }}</h1>
                <p class="detail-desc">{{ product.description }}</p>
                <div class="detail-price-box">
                    <span class="detail-price">{{ formatPrice(product.price) }}</span>
                    <span class="detail-original" v-if="product.originalPrice">¥{{ formatPrice(product.originalPrice) }}</span>
                    <el-tag v-if="product.originalPrice" type="danger" size="small" style="margin-left:12px">
                        省 ¥{{ formatPrice(product.originalPrice - product.price) }}
                    </el-tag>
                </div>
                <div class="detail-info-grid">
                    <div class="detail-info-item">📦 库存: <strong>{{ product.stock }}</strong></div>
                    <div class="detail-info-item">🔥 已售: <strong>{{ product.sales || 0 }}</strong></div>
                    <div class="detail-info-item">🏷️ 分类: <strong>{{ product.categoryName || '未分类' }}</strong></div>
                    <div class="detail-info-item">✅ 状态: <strong>{{ product.status === 1 ? '在售' : '下架' }}</strong></div>
                </div>
                <div style="margin-bottom:16px">
                    <span style="color:#909399;margin-right:16px">数量</span>
                    <el-input-number v-model="quantity" :min="1" :max="product.stock" size="large" />
                </div>
                <div class="detail-actions">
                    <el-button type="warning" size="large" @click="addToCart" :disabled="product.stock <= 0">
                        🛒 加入购物车
                    </el-button>
                    <el-button type="danger" size="large" @click="buyNow" :disabled="product.stock <= 0">
                        ⚡ 立即购买
                    </el-button>
                </div>
            </div>
        </div>
    </div>
    `,
    setup() {
        const route = VueRouter.useRoute();
        const router = VueRouter.useRouter();
        const product = ref(null);
        const quantity = ref(1);
        const loading = ref(true);

        onMounted(async () => {
            try {
                const res = await api.get('/product/detail/' + route.params.id);
                if (res.code === 200) product.value = res.data;
            } catch (e) { console.error(e); }
            loading.value = false;
        });

        const addToCart = async () => {
            if (!localStorage.getItem('accessToken')) {
                ElMessage.warning('请先登录');
                return router.push('/login');
            }
            try {
                const res = await api.post('/cart/add', { productId: product.value.id, quantity: quantity.value });
                if (res.code === 200) ElMessage.success('已加入购物车');
                else ElMessage.error(res.message);
            } catch (e) {}
        };

        const buyNow = async () => {
            if (!localStorage.getItem('accessToken')) {
                ElMessage.warning('请先登录');
                return router.push('/login');
            }
            await addToCart();
            router.push('/cart');
        };

        return { product, quantity, loading, addToCart, buyNow, getEmoji: getProductEmoji, formatPrice };
    }
};

// ---------- 购物车 ----------
const CartPage = {
    template: `
    <div>
        <el-breadcrumb class="page-breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>购物车</el-breadcrumb-item>
        </el-breadcrumb>
        <div v-if="cartItems.length" class="cart-container">
            <div class="cart-list">
                <div class="cart-header">购物车 ({{ cartItems.length }} 件商品)</div>
                <div v-for="item in cartItems" :key="item.productId" class="cart-item">
                    <div class="cart-item-img" @click="$router.push('/product/' + item.productId)" style="cursor:pointer">
                        {{ getEmoji(item.productId) }}
                    </div>
                    <div class="cart-item-info">
                        <div class="cart-item-name">{{ item.productName }}</div>
                        <div class="cart-item-price">¥{{ formatPrice(item.price) }}</div>
                    </div>
                    <el-input-number v-model="item.quantity" :min="1" :max="99" size="small"
                        @change="updateQuantity(item)" />
                    <div style="width:100px;text-align:right;font-weight:600;color:#f56c6c">
                        ¥{{ formatPrice(item.subtotal) }}
                    </div>
                    <el-button :icon="Delete" circle size="small" @click="removeItem(item.productId)" />
                </div>
            </div>
            <div class="cart-summary">
                <div class="summary-title">订单摘要</div>
                <div class="summary-row">
                    <span>商品数量</span>
                    <span>{{ totalQuantity }} 件</span>
                </div>
                <div class="summary-row">
                    <span>商品总价</span>
                    <span>¥{{ formatPrice(totalPrice) }}</span>
                </div>
                <div class="summary-row">
                    <span>运费</span>
                    <span style="color:#67c23a">免运费</span>
                </div>
                <div class="summary-total">
                    <span>合计</span>
                    <span class="summary-total-price">¥{{ formatPrice(totalPrice) }}</span>
                </div>
                <el-button type="danger" size="large" style="width:100%;margin-top:20px;height:48px;font-size:16px"
                    @click="createOrder">
                    提交订单
                </el-button>
                <el-button size="large" style="width:100%;margin-top:8px" @click="clearCart">
                    清空购物车
                </el-button>
            </div>
        </div>
        <div v-else class="empty-state">
            <div class="empty-icon">🛒</div>
            <div class="empty-text">购物车还是空的，去挑选一些商品吧</div>
            <el-button type="primary" @click="$router.push('/products')">去购物</el-button>
        </div>
    </div>
    `,
    setup() {
        const router = VueRouter.useRouter();
        const cartItems = ref([]);
        const loading = ref(false);

        const loadCart = async () => {
            try {
                const res = await api.get('/cart');
                if (res.code === 200 && res.data) {
                    cartItems.value = res.data.items || [];
                }
            } catch (e) { console.error(e); }
        };

        const totalQuantity = computed(() => cartItems.value.reduce((s, i) => s + i.quantity, 0));
        const totalPrice = computed(() => cartItems.value.reduce((s, i) => s + (i.subtotal || i.price * i.quantity), 0));

        const updateQuantity = async (item) => {
            try {
                await api.put('/cart/update', { productId: item.productId, quantity: item.quantity });
            } catch (e) { loadCart(); }
        };

        const removeItem = async (productId) => {
            try {
                await api.delete('/cart/remove/' + productId);
                ElMessage.success('已移除');
                loadCart();
            } catch (e) {}
        };

        const clearCart = async () => {
            try {
                await ElMessageBox.confirm('确定要清空购物车吗？', '提示', { type: 'warning' });
                await api.delete('/cart/clear');
                cartItems.value = [];
                ElMessage.success('已清空');
            } catch (e) {}
        };

        const createOrder = async () => {
            try {
                // 1. 获取幂等Token
                const tokenRes = await api.get('/order/idempotent-token');
                if (tokenRes.code !== 200) return ElMessage.error('获取Token失败');
                const idempotentToken = tokenRes.data;

                // 2. 构建订单
                const items = cartItems.value.map(i => ({
                    productId: i.productId,
                    quantity: i.quantity
                }));
                const orderRes = await api.post('/order/create', {
                    idempotentToken,
                    items,
                    remark: ''
                });
                if (orderRes.code === 200) {
                    ElMessage.success('下单成功！');
                    router.push('/orders');
                } else {
                    ElMessage.error(orderRes.message || '下单失败');
                }
            } catch (e) { console.error(e); }
        };

        onMounted(loadCart);
        return { cartItems, totalQuantity, totalPrice, updateQuantity, removeItem, clearCart, createOrder, getEmoji: getProductEmoji, formatPrice, Delete: ElementPlusIconsVue.Delete };
    }
};

// ---------- 秒杀 ----------
const SeckillPage = {
    template: `
    <div>
        <div class="seckill-banner">
            <h1 class="seckill-title">⚡ 限时秒杀</h1>
            <p class="seckill-subtitle">超低价格，限量抢购，先到先得！</p>
        </div>
        <div v-loading="loading">
            <div class="seckill-grid" v-if="activities.length">
                <div v-for="a in activities" :key="a.id" class="seckill-card">
                    <div class="seckill-product-name">{{ a.productName || '秒杀商品 #' + a.id }}</div>
                    <div class="seckill-prices">
                        <span class="seckill-price">{{ formatPrice(a.seckillPrice) }}</span>
                        <span class="seckill-original">¥{{ formatPrice(a.originalPrice) }}</span>
                        <el-tag type="danger" size="small">
                            {{ Math.round((1 - a.seckillPrice / a.originalPrice) * 100) }}% OFF
                        </el-tag>
                    </div>
                    <div class="seckill-progress">
                        <div class="seckill-stock-text">
                            <span>已抢 {{ a.totalStock - a.stockCount }} 件</span>
                            <span>剩余 {{ a.stockCount }} 件</span>
                        </div>
                        <el-progress :percentage="Math.round((a.totalStock - a.stockCount) / a.totalStock * 100)"
                            :color="'#ff416c'" :stroke-width="12" />
                    </div>
                    <div style="margin-top:8px;font-size:13px;color:#909399">
                        {{ formatTime(a.startTime) }} ~ {{ formatTime(a.endTime) }}
                    </div>
                    <el-button type="danger" style="width:100%;margin-top:16px" size="large"
                        @click="doSeckill(a)" :disabled="a.stockCount <= 0">
                        {{ a.stockCount <= 0 ? '已抢光' : '立即抢购' }}
                    </el-button>
                </div>
            </div>
            <div v-else class="empty-state">
                <div class="empty-icon">⚡</div>
                <div class="empty-text">暂无秒杀活动</div>
            </div>
        </div>
    </div>
    `,
    setup() {
        const router = VueRouter.useRouter();
        const activities = ref([]);
        const loading = ref(true);

        const formatTime = (t) => {
            if (!t) return '';
            return t.replace('T', ' ').substring(0, 16);
        };

        onMounted(async () => {
            try {
                const res = await api.get('/seckill/list');
                if (res.code === 200) activities.value = res.data || [];
            } catch (e) { console.error(e); }
            loading.value = false;
        });

        const doSeckill = async (activity) => {
            if (!localStorage.getItem('accessToken')) {
                ElMessage.warning('请先登录');
                return router.push('/login');
            }
            try {
                const res = await api.post('/seckill/do', { seckillActivityId: activity.id });
                if (res.code === 200) {
                    ElMessage.success('秒杀成功！快去查看订单吧');
                    router.push('/orders');
                } else {
                    ElMessage.error(res.message || '秒杀失败');
                }
            } catch (e) {}
        };

        return { activities, loading, doSeckill, formatTime, formatPrice };
    }
};

// ---------- 订单列表 ----------
const OrderListPage = {
    template: `
    <div>
        <el-breadcrumb class="page-breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>我的订单</el-breadcrumb-item>
        </el-breadcrumb>
        <h2 class="section-title" style="margin-bottom:24px">我的订单</h2>
        <div v-loading="loading">
            <div v-if="orders.length">
                <div v-for="order in orders" :key="order.orderNo" class="order-card">
                    <div class="order-card-header">
                        <div>
                            <span class="order-no">订单号: {{ order.orderNo }}</span>
                            <span style="margin-left:16px;font-size:13px;color:#909399">{{ formatTime(order.createTime) }}</span>
                        </div>
                        <el-tag :type="getStatus(order.status).type" class="status-tag">
                            {{ getStatus(order.status).text }}
                        </el-tag>
                    </div>
                    <div class="order-card-body">
                        <div v-for="item in (order.items || [])" :key="item.id" class="order-item-row">
                            <div class="order-item-img">{{ getEmoji(item.productId) }}</div>
                            <div style="flex:1">
                                <div style="font-weight:500">{{ item.productName }}</div>
                                <div style="font-size:13px;color:#909399">x{{ item.quantity }}</div>
                            </div>
                            <div style="font-weight:600;color:#f56c6c">¥{{ formatPrice(item.totalPrice || item.price * item.quantity) }}</div>
                        </div>
                    </div>
                    <div class="order-card-footer">
                        <div class="order-total">
                            合计: <span class="order-total-price">¥{{ formatPrice(order.totalAmount) }}</span>
                        </div>
                        <el-button v-if="order.status === 0" type="danger" @click="payOrder(order)">去支付</el-button>
                        <el-button v-if="order.status === 0" @click="cancelOrder(order)">取消订单</el-button>
                        <el-button v-if="order.status === 2" type="primary" @click="confirmReceive(order)">确认收货</el-button>
                    </div>
                </div>
            </div>
            <div v-else class="empty-state">
                <div class="empty-icon">📋</div>
                <div class="empty-text">暂无订单</div>
                <el-button type="primary" @click="$router.push('/products')">去购物</el-button>
            </div>
        </div>
        <div class="pagination-wrap" v-if="total > pageSize">
            <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize"
                v-model:current-page="page" @current-change="loadOrders" />
        </div>
    </div>
    `,
    setup() {
        const orders = ref([]);
        const page = ref(1);
        const pageSize = 10;
        const total = ref(0);
        const loading = ref(true);

        const formatTime = (t) => t ? t.replace('T', ' ').substring(0, 19) : '';
        const getStatus = (s) => orderStatusMap[s] || { text: '未知', type: 'info' };

        const loadOrders = async () => {
            loading.value = true;
            try {
                const res = await api.get('/order/my-orders', { params: { page: page.value, size: pageSize } });
                if (res.code === 200) {
                    orders.value = res.data.records || res.data || [];
                    total.value = res.data.total || 0;
                }
            } catch (e) { console.error(e); }
            loading.value = false;
        };

        const cancelOrder = async (order) => {
            try {
                await ElMessageBox.confirm('确认取消此订单?', '提示', { type: 'warning' });
                const res = await api.post('/order/cancel/' + order.orderNo);
                if (res.code === 200) {
                    ElMessage.success('已取消');
                    loadOrders();
                } else ElMessage.error(res.message);
            } catch (e) {}
        };

        const payOrder = async (order) => {
            try {
                const res = await api.post('/payment/create', {
                    orderNo: order.orderNo,
                    payType: 1
                });
                if (res.code === 200) {
                    // 模拟支付回调
                    await api.post('/payment/callback', {
                        orderNo: order.orderNo,
                        success: true
                    });
                    ElMessage.success('支付成功！');
                    loadOrders();
                } else ElMessage.error(res.message);
            } catch (e) {}
        };

        const confirmReceive = async (order) => {
            try {
                await ElMessageBox.confirm('确认已收到商品?', '提示');
                const res = await api.post('/order/confirm/' + order.orderNo);
                if (res.code === 200) {
                    ElMessage.success('已确认收货');
                    loadOrders();
                } else ElMessage.error(res.message);
            } catch (e) {}
        };

        onMounted(loadOrders);
        return { orders, page, pageSize, total, loading, loadOrders, cancelOrder, payOrder, confirmReceive, formatTime, getStatus, getEmoji: getProductEmoji, formatPrice };
    }
};

// ---------- 登录 ----------
const LoginPage = {
    template: `
    <div class="auth-container">
        <div class="auth-card">
            <h2 class="auth-title">欢迎回来</h2>
            <p class="auth-subtitle">登录你的 MallOrder 账号</p>
            <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
                <el-form-item label="用户名" prop="username">
                    <el-input v-model="form.username" placeholder="请输入用户名" size="large" prefix-icon="User" />
                </el-form-item>
                <el-form-item label="密码" prop="password">
                    <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large"
                        prefix-icon="Lock" show-password @keyup.enter="handleLogin" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" :loading="loading" @click="handleLogin" size="large">登 录</el-button>
                </el-form-item>
            </el-form>
            <div class="auth-link">
                还没有账号？<a @click="$router.push('/register')">立即注册</a>
            </div>
        </div>
    </div>
    `,
    setup() {
        const router = VueRouter.useRouter();
        const formRef = ref(null);
        const loading = ref(false);
        const form = reactive({ username: '', password: '' });
        const rules = {
            username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
            password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
        };

        const handleLogin = async () => {
            const valid = await formRef.value?.validate().catch(() => false);
            if (!valid) return;
            loading.value = true;
            try {
                const res = await api.post('/user/login', form);
                if (res.code === 200) {
                    localStorage.setItem('accessToken', res.data.accessToken);
                    localStorage.setItem('refreshToken', res.data.refreshToken);
                    // 获取用户信息
                    const userRes = await api.get('/user/info');
                    if (userRes.code === 200) {
                        localStorage.setItem('user', JSON.stringify(userRes.data));
                    }
                    ElMessage.success('登录成功');
                    router.push('/');
                    // 强制刷新 App 状态
                    setTimeout(() => location.reload(), 200);
                } else {
                    ElMessage.error(res.message || '登录失败');
                }
            } catch (e) {}
            loading.value = false;
        };

        return { form, rules, formRef, loading, handleLogin };
    }
};

// ---------- 注册 ----------
const RegisterPage = {
    template: `
    <div class="auth-container">
        <div class="auth-card">
            <h2 class="auth-title">创建账号</h2>
            <p class="auth-subtitle">注册 MallOrder 账号，开始购物之旅</p>
            <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
                <el-form-item label="用户名" prop="username">
                    <el-input v-model="form.username" placeholder="4-20位字母数字" size="large" prefix-icon="User" />
                </el-form-item>
                <el-form-item label="密码" prop="password">
                    <el-input v-model="form.password" type="password" placeholder="6-20位密码" size="large"
                        prefix-icon="Lock" show-password />
                </el-form-item>
                <el-form-item label="昵称" prop="nickname">
                    <el-input v-model="form.nickname" placeholder="你的昵称" size="large" />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                    <el-input v-model="form.phone" placeholder="11位手机号" size="large" prefix-icon="Phone" />
                </el-form-item>
                <el-form-item>
                    <el-button type="primary" :loading="loading" @click="handleRegister" size="large">注 册</el-button>
                </el-form-item>
            </el-form>
            <div class="auth-link">
                已有账号？<a @click="$router.push('/login')">去登录</a>
            </div>
        </div>
    </div>
    `,
    setup() {
        const router = VueRouter.useRouter();
        const formRef = ref(null);
        const loading = ref(false);
        const form = reactive({ username: '', password: '', nickname: '', phone: '' });
        const rules = {
            username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 4, max: 20, message: '长度4-20位', trigger: 'blur' }],
            password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, max: 20, message: '长度6-20位', trigger: 'blur' }],
            nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
            phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }]
        };

        const handleRegister = async () => {
            const valid = await formRef.value?.validate().catch(() => false);
            if (!valid) return;
            loading.value = true;
            try {
                const res = await api.post('/user/register', form);
                if (res.code === 200) {
                    ElMessage.success('注册成功，请登录');
                    router.push('/login');
                } else {
                    ElMessage.error(res.message || '注册失败');
                }
            } catch (e) {}
            loading.value = false;
        };

        return { form, rules, formRef, loading, handleRegister };
    }
};

// ==================== 路由 ====================
const routes = [
    { path: '/', component: HomePage },
    { path: '/products', component: ProductListPage },
    { path: '/product/:id', component: ProductDetailPage },
    { path: '/cart', component: CartPage, meta: { auth: true } },
    { path: '/seckill', component: SeckillPage },
    { path: '/orders', component: OrderListPage, meta: { auth: true } },
    { path: '/login', component: LoginPage },
    { path: '/register', component: RegisterPage },
];

const router = createRouter({
    history: createWebHashHistory(),
    routes,
    scrollBehavior: () => ({ top: 0 })
});

// 路由守卫
router.beforeEach((to, from, next) => {
    if (to.meta.auth && !localStorage.getItem('accessToken')) {
        ElMessage.warning('请先登录');
        next('/login');
    } else {
        next();
    }
});

// ==================== 创建应用 ====================
const app = createApp({
    setup() {
        const route = VueRouter.useRoute();
        const router = VueRouter.useRouter();

        const activeMenu = computed(() => route.path);
        const isLoggedIn = computed(() => !!localStorage.getItem('accessToken'));
        const user = computed(() => {
            try { return JSON.parse(localStorage.getItem('user') || '{}'); } catch { return {}; }
        });
        const userInitial = computed(() => (user.value.nickname || user.value.username || 'U')[0].toUpperCase());
        const cartCount = ref(0);

        // 加载购物车数量
        const loadCartCount = async () => {
            if (!isLoggedIn.value) { cartCount.value = 0; return; }
            try {
                const res = await api.get('/cart');
                if (res.code === 200 && res.data) {
                    cartCount.value = (res.data.items || []).length;
                }
            } catch (e) { cartCount.value = 0; }
        };

        const handleUserCommand = (cmd) => {
            if (cmd === 'orders') router.push('/orders');
            else if (cmd === 'logout') {
                localStorage.removeItem('accessToken');
                localStorage.removeItem('refreshToken');
                localStorage.removeItem('user');
                ElMessage.success('已退出登录');
                router.push('/');
                cartCount.value = 0;
                setTimeout(() => location.reload(), 200);
            }
        };

        onMounted(loadCartCount);
        // 路由变化时刷新购物车数量
        watch(() => route.path, loadCartCount);

        return {
            activeMenu, isLoggedIn, user, userInitial, cartCount,
            handleUserCommand,
            ShoppingCart: ElementPlusIconsVue.ShoppingCart
        };
    }
});

// 注册 Element Plus
app.use(ElementPlus, { locale: ElementPlusLocaleZhCn });
// 注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component);
}
app.use(router);
app.mount('#app');
