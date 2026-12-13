(() => {
    const state = {
        token: sessionStorage.getItem("soa_jwt_token") || "",
        userName: sessionStorage.getItem("soa_user_name") || "",
        products: [],
        orders: [],
        orderFilter: "all",
        cart: [],
        activeOrder: null,
        activeFulfillment: null
    };

    const $ = (id) => document.getElementById(id);

    function formatMoney(val) {
        const num = Number(val || 0);
        return new Intl.NumberFormat("vi-VN").format(Math.round(num)) + " ₫";
    }

    function formatStatus(status) {
        if (status === "completed") return "Hoàn tất";
        if (status === "cancelled") return "Đã hủy";
        return "Chờ xử lý";
    }

    function escapeHtml(str) {
        return String(str ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    let toastTimer = null;
    function showToast(message, type = "info") {
        const toast = $("toast");
        toast.textContent = message;
        toast.className = "toast " + (type === "error" ? "error" : type === "success" ? "success" : "");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toast.classList.add("hidden"), 3800);
    }

    async function apiFetch(path, options = {}) {
        const headers = Object.assign({ "Content-Type": "application/json" }, options.headers || {});
        if (state.token && !options.skipAuth) {
            headers["Authorization"] = "Bearer " + state.token;
        }
        const res = await fetch(path, { ...options, headers });
        const text = await res.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch {
            data = { message: text };
        }
        if (!res.ok) {
            const msg = (data && data.message) ? data.message : `Yêu cầu thất bại (${res.status})`;
            throw new Error(msg);
        }
        return data;
    }

    function setAuthenticatedUI(isAuth) {
        $("authSection").classList.toggle("hidden", isAuth);
        $("workspace").classList.toggle("hidden", !isAuth);
        $("mainNav").classList.toggle("hidden", !isAuth);
        $("userChip").classList.toggle("hidden", !isAuth);
        if (isAuth) {
            const name = state.userName || "admin";
            $("userChipName").textContent = name;
            $("userAvatar").textContent = name.charAt(0).toUpperCase();
            loadProducts();
            loadOrders();
            loadAnalytics();
        }
    }

    async function loadProducts() {
        try {
            const products = await apiFetch("/api/workflow/products");
            state.products = Array.isArray(products) ? products : [];
            renderProducts();
        } catch (err) {
            $("productGrid").innerHTML = `<p class="empty-text">Không thể tải sản phẩm: ${escapeHtml(err.message)}</p>`;
            showToast(err.message, "error");
        }
    }

    function renderProducts() {
        const keyword = ($("productSearch").value || "").trim().toLowerCase();
        const filtered = state.products.filter((p) =>
            !keyword || (p.name || "").toLowerCase().includes(keyword) || (p.description || "").toLowerCase().includes(keyword)
        );
        const grid = $("productGrid");
        if (filtered.length === 0) {
            grid.innerHTML = `<p class="empty-text">Không tìm thấy sản phẩm phù hợp.</p>`;
            return;
        }
        grid.innerHTML = filtered.map((p) => {
            const qty = p.quantity ?? 0;
            const outOfStock = qty <= 0;
            const stockClass = outOfStock ? "out" : qty <= 5 ? "low" : "";
            const inCart = state.cart.find((c) => c.productId === p.id);
            const btnLabel = outOfStock
                ? "Hết hàng"
                : inCart
                    ? `Thêm nữa (đã chọn ${inCart.quantity})`
                    : "Thêm vào giỏ";

            return `
                <article class="product-card ${inCart ? "in-cart" : ""}">
                    <div>
                        <h3 class="product-title">${escapeHtml(p.name)}</h3>
                        <p class="product-desc">${escapeHtml(p.description || "")}</p>
                    </div>
                    <div class="product-foot">
                        <div class="product-meta">
                            <span class="price">${formatMoney(p.price)}</span>
                            <span class="stock-tag ${stockClass}">${outOfStock ? "Hết hàng" : "Còn " + qty}</span>
                        </div>
                        <button class="btn ${inCart ? "btn-primary" : "btn-secondary"} btn-sm btn-block"
                                data-add-product="${p.id}" ${outOfStock ? "disabled" : ""}>
                            ${btnLabel}
                        </button>
                    </div>
                </article>
            `;
        }).join("");
    }

    function addToCart(productId) {
        const product = state.products.find((p) => p.id === productId);
        if (!product || product.quantity <= 0) return;

        const existing = state.cart.find((c) => c.productId === productId);
        if (existing) {
            if (existing.quantity >= product.quantity) {
                showToast(`Sản phẩm "${product.name}" chỉ còn ${product.quantity} trong kho.`, "error");
                return;
            }
            existing.quantity += 1;
        } else {
            state.cart.push({
                productId: product.id,
                name: product.name,
                price: Number(product.price || 0),
                stock: product.quantity,
                quantity: 1
            });
        }
        renderCart();
        renderProducts();
    }

    function changeCartQty(productId, delta) {
        const item = state.cart.find((c) => c.productId === productId);
        if (!item) return;
        const nextQty = item.quantity + delta;
        if (nextQty <= 0) {
            state.cart = state.cart.filter((c) => c.productId !== productId);
        } else if (nextQty > item.stock) {
            showToast(`Sản phẩm chỉ còn ${item.stock} trong kho.`, "error");
            return;
        } else {
            item.quantity = nextQty;
        }
        renderCart();
        renderProducts();
    }

    function renderCart() {
        const list = $("cartList");
        const totalUnits = state.cart.reduce((sum, item) => sum + item.quantity, 0);
        $("cartCountBadge").textContent = totalUnits;

        if (state.cart.length === 0) {
            list.innerHTML = `<p class="empty-text">Chọn sản phẩm bên trái để thêm vào đơn hàng.</p>`;
            $("cartSubtotal").textContent = "0 ₫";
            $("cartEstProfit").textContent = "0 ₫";
            return;
        }

        let subtotal = 0;
        list.innerHTML = state.cart.map((item) => {
            const lineTotal = item.price * item.quantity;
            subtotal += lineTotal;
            return `
                <div class="cart-item">
                    <div class="cart-item-info">
                        <div class="cart-item-name" title="${escapeHtml(item.name)}">${escapeHtml(item.name)}</div>
                        <div class="cart-item-price">${formatMoney(item.price)}</div>
                    </div>
                    <div class="qty-stepper">
                        <button class="qty-btn" type="button" data-qty-dec="${item.productId}" aria-label="Giảm">−</button>
                        <span class="qty-value">${item.quantity}</span>
                        <button class="qty-btn" type="button" data-qty-inc="${item.productId}" aria-label="Tăng">+</button>
                    </div>
                    <span class="cart-item-total">${formatMoney(lineTotal)}</span>
                </div>
            `;
        }).join("");

        const costRatio = Math.min(1, Math.max(0, Number($("costRatio").value || 0.7)));
        const estProfit = subtotal * (1 - costRatio);
        $("cartSubtotal").textContent = formatMoney(subtotal);
        $("cartEstProfit").textContent = formatMoney(estProfit);
    }

    function buildOrderPayload() {
        const customerName = $("customerName").value.trim();
        const customerEmail = $("customerEmail").value.trim();
        if (!customerName || !customerEmail) {
            throw new Error("Vui lòng nhập đầy đủ tên và email khách hàng.");
        }
        if (state.cart.length === 0) {
            throw new Error("Giỏ hàng đang trống. Hãy chọn ít nhất một sản phẩm.");
        }
        return {
            customer_name: customerName,
            customer_email: customerEmail,
            cost_ratio: Number($("costRatio").value || 0.7),
            payment_method: $("paymentMethod").value,
            shipping_provider: $("shippingProvider").value,
            items: state.cart.map((item) => ({
                product_id: item.productId,
                quantity: item.quantity,
                unit_price: item.price
            }))
        };
    }

    function renderActiveOrder(order, fulfillment = null, reportDone = false) {
        state.activeOrder = order;
        if (fulfillment) state.activeFulfillment = fulfillment;

        $("activeOrderCard").classList.remove("hidden");
        $("activeOrderTitle").textContent = `Đơn hàng #${order.id}`;

        const badge = $("activeOrderStatusBadge");
        badge.textContent = formatStatus(order.status);
        badge.className = "status-badge status-" + (order.status || "pending");

        const fulfillmentHtml = state.activeFulfillment
            ? `<div>Thanh toán: <strong>${escapeHtml(state.activeFulfillment.paymentMethod)}</strong></div>
               <div>Vận chuyển: <strong>${escapeHtml(state.activeFulfillment.shippingProvider)}</strong></div>`
            : `<div>Thanh toán: <strong>Chưa thanh toán</strong></div>
               <div>Vận chuyển: <strong>Chưa giao hàng</strong></div>`;

        $("activeOrderMeta").innerHTML = `
            <div>Khách hàng: <strong>${escapeHtml(order.customerName)}</strong></div>
            <div>Tổng tiền: <strong>${formatMoney(order.totalAmount)}</strong></div>
            ${fulfillmentHtml}
        `;

        const isCompleted = order.status === "completed";
        $("btnStep3Complete").classList.toggle("hidden", isCompleted);
        $("btnStep4Report").classList.toggle("hidden", !isCompleted || reportDone);
        $("btnStep4Report").disabled = !isCompleted || reportDone;
        $("btnGoAnalytics").classList.toggle("hidden", !reportDone);
    }

    async function handlePlaceOrder() {
        try {
            const payload = buildOrderPayload();
            $("btnStep2PlaceOrder").disabled = true;
            const res = await apiFetch("/api/workflow/orders", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            state.activeFulfillment = null;
            renderActiveOrder(res.data.order, null, false);
            state.cart = [];
            renderCart();
            showToast(`Đã tạo đơn hàng #${res.data.order.id} (chờ xử lý).`, "success");
            await Promise.all([loadProducts(), loadOrders()]);
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            $("btnStep2PlaceOrder").disabled = false;
        }
    }

    async function handleCompleteOrder(orderId) {
        const targetId = orderId || (state.activeOrder && state.activeOrder.id);
        if (!targetId) return;
        try {
            const res = await apiFetch(`/api/workflow/orders/${targetId}/complete`, {
                method: "PUT",
                body: JSON.stringify({
                    status: "completed",
                    payment_method: $("paymentMethod").value,
                    shipping_provider: $("shippingProvider").value
                })
            });
            renderActiveOrder(res.data.order, res.data.fulfillment, false);
            showToast(`Đơn hàng #${targetId} đã hoàn tất thanh toán và giao hàng.`, "success");
            await loadOrders();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleGenerateReports(orderId) {
        const targetId = orderId || (state.activeOrder && state.activeOrder.id);
        if (!targetId) return;
        try {
            const res = await apiFetch("/api/workflow/reports/generate", {
                method: "POST",
                body: JSON.stringify({
                    order_id: targetId,
                    cost_ratio: Number($("costRatio").value || 0.7)
                })
            });
            renderActiveOrder(res.data.order, state.activeFulfillment, true);
            showToast(`Đã ghi nhận báo cáo doanh thu cho đơn hàng #${targetId}.`, "success");
            await loadAnalytics();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleFullCheckout() {
        try {
            const payload = buildOrderPayload();
            $("btnFullCheckout").disabled = true;
            const res = await apiFetch("/api/workflow/checkout/full", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            renderActiveOrder(res.data.order, res.data.fulfillment, true);
            state.cart = [];
            renderCart();
            showToast(`Thanh toán thành công đơn hàng #${res.data.order.id}.`, "success");
            await Promise.all([loadProducts(), loadOrders(), loadAnalytics()]);
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            $("btnFullCheckout").disabled = false;
        }
    }

    async function loadOrders() {
        try {
            const orders = await apiFetch("/api/workflow/orders");
            state.orders = Array.isArray(orders) ? orders : [];
            const pendingCount = state.orders.filter((o) => o.status === "pending").length;
            const badge = $("pendingOrderBadge");
            badge.textContent = pendingCount;
            badge.classList.toggle("hidden", pendingCount === 0);
            renderOrders();
        } catch (err) {
            $("ordersTableBody").innerHTML = `<tr><td colspan="7" class="empty-text">Không thể tải đơn hàng: ${escapeHtml(err.message)}</td></tr>`;
        }
    }

    function renderOrders() {
        const filtered = state.orders.filter((o) =>
            state.orderFilter === "all" ? true : o.status === state.orderFilter
        );
        const tbody = $("ordersTableBody");
        if (filtered.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="empty-text">Không có đơn hàng nào.</td></tr>`;
            return;
        }
        tbody.innerHTML = filtered.map((o) => `
            <tr>
                <td><strong>#${o.id}</strong></td>
                <td>${escapeHtml(o.customerName)}</td>
                <td>${escapeHtml(o.customerEmail)}</td>
                <td>${(o.items || []).length}</td>
                <td><strong>${formatMoney(o.totalAmount)}</strong></td>
                <td><span class="status-badge status-${escapeHtml(o.status)}">${formatStatus(o.status)}</span></td>
                <td class="cell-actions">
                    ${o.status === "pending"
                        ? `<button class="btn btn-primary btn-sm" data-complete-order="${o.id}">Hoàn tất đơn</button>`
                        : ""}
                    ${o.status === "completed"
                        ? `<button class="btn btn-secondary btn-sm" data-report-order="${o.id}">Lập báo cáo</button>`
                        : ""}
                </td>
            </tr>
        `).join("");
    }

    async function loadAnalytics() {
        try {
            const res = await apiFetch("/api/workflow/analytics");
            const summary = res.data || {};
            $("kpiRevenue").textContent = formatMoney(summary.totalRevenue);
            $("kpiCost").textContent = formatMoney(summary.totalCost);
            $("kpiProfit").textContent = formatMoney(summary.totalProfit);
            $("kpiMargin").textContent = `Biên lợi nhuận: ${summary.profitMarginPercent ?? 0}%`;
            $("kpiUnitsSold").textContent = summary.totalUnitsSold ?? 0;
            $("kpiOrderCount").textContent = `${summary.totalOrderReports ?? 0} đơn hàng`;
            $("kpiProductCount").textContent = `${summary.totalProductReports ?? 0} bản ghi sản phẩm`;

            const orderReports = summary.orderReports || [];
            $("orderReportsBody").innerHTML = orderReports.length === 0
                ? `<tr><td colspan="6" class="empty-text">Chưa có báo cáo đơn hàng nào.</td></tr>`
                : orderReports.map((r) => `
                    <tr>
                        <td>#${r.id}</td>
                        <td>Đơn #${r.order_id}</td>
                        <td>${formatMoney(r.total_revenue)}</td>
                        <td>${formatMoney(r.total_cost)}</td>
                        <td><strong>${formatMoney(r.total_profit)}</strong></td>
                        <td class="cell-actions"><button class="btn-text" data-view-order-report="${r.id}">Xem</button></td>
                    </tr>
                `).join("");

            const productReports = summary.productReports || [];
            $("productReportsBody").innerHTML = productReports.length === 0
                ? `<tr><td colspan="7" class="empty-text">Chưa có báo cáo sản phẩm nào.</td></tr>`
                : productReports.map((r) => `
                    <tr>
                        <td>#${r.id}</td>
                        <td>SP #${r.product_id}</td>
                        <td>${r.total_sold ?? 0}</td>
                        <td>${r.stock_quantity ?? 0}</td>
                        <td>${formatMoney(r.revenue)}</td>
                        <td><strong>${formatMoney(r.profit)}</strong></td>
                        <td class="cell-actions"><button class="btn-text" data-view-product-report="${r.id}">Xem</button></td>
                    </tr>
                `).join("");
        } catch (err) {
            showToast("Không thể tải báo cáo: " + err.message, "error");
        }
    }

    function openOrderReportModal(r) {
        $("modalTitle").textContent = `Báo cáo đơn hàng #${r.order_id}`;
        const children = Array.isArray(r.product_reports) ? r.product_reports : [];
        const itemsTable = children.length > 0 ? `
            <table>
                <thead>
                    <tr>
                        <th>Sản phẩm</th>
                        <th>Đã bán</th>
                        <th>Tồn kho</th>
                        <th>Doanh thu</th>
                        <th>Chi phí</th>
                        <th>Lợi nhuận</th>
                    </tr>
                </thead>
                <tbody>
                    ${children.map((p) => `
                        <tr>
                            <td>SP #${p.product_id}</td>
                            <td>${p.total_sold ?? 0}</td>
                            <td>${p.stock_quantity ?? 0}</td>
                            <td>${formatMoney(p.revenue)}</td>
                            <td>${formatMoney(p.cost)}</td>
                            <td><strong>${formatMoney(p.profit)}</strong></td>
                        </tr>
                    `).join("")}
                </tbody>
            </table>` : "";

        $("modalBody").innerHTML = `
            <div class="detail-list">
                <div class="detail-item"><span>Mã báo cáo</span><strong>#${r.id}</strong></div>
                <div class="detail-item"><span>Mã đơn hàng</span><strong>#${r.order_id}</strong></div>
                <div class="detail-item"><span>Tổng doanh thu</span><strong>${formatMoney(r.total_revenue)}</strong></div>
                <div class="detail-item"><span>Tổng chi phí</span><strong>${formatMoney(r.total_cost)}</strong></div>
                <div class="detail-item"><span>Lợi nhuận</span><strong>${formatMoney(r.total_profit)}</strong></div>
            </div>
            ${itemsTable}
        `;
        $("detailModal").classList.remove("hidden");
    }

    function openProductReportModal(r) {
        $("modalTitle").textContent = `Báo cáo sản phẩm #${r.product_id}`;
        $("modalBody").innerHTML = `
            <div class="detail-list">
                <div class="detail-item"><span>Mã báo cáo</span><strong>#${r.id}</strong></div>
                <div class="detail-item"><span>Mã sản phẩm</span><strong>#${r.product_id}</strong></div>
                <div class="detail-item"><span>Số lượng đã bán</span><strong>${r.total_sold ?? 0}</strong></div>
                <div class="detail-item"><span>Tồn kho hiện tại</span><strong>${r.stock_quantity ?? 0}</strong></div>
                <div class="detail-item"><span>Doanh thu</span><strong>${formatMoney(r.revenue)}</strong></div>
                <div class="detail-item"><span>Chi phí</span><strong>${formatMoney(r.cost)}</strong></div>
                <div class="detail-item"><span>Lợi nhuận</span><strong>${formatMoney(r.profit)}</strong></div>
            </div>
        `;
        $("detailModal").classList.remove("hidden");
    }

    function closeModal() {
        $("detailModal").classList.add("hidden");
    }

    function switchTab(tabId) {
        document.querySelectorAll(".nav-tab").forEach((t) => t.classList.toggle("active", t.dataset.tab === tabId));
        document.querySelectorAll(".tab-panel").forEach((p) => p.classList.toggle("active", p.id === tabId));
        if (tabId === "tabOrders") loadOrders();
        if (tabId === "tabAnalytics") loadAnalytics();
    }

    $("loginForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            $("btnLogin").disabled = true;
            const res = await apiFetch("/api/workflow/auth/login", {
                method: "POST",
                skipAuth: true,
                body: JSON.stringify({
                    userName: $("username").value.trim(),
                    password: $("password").value
                })
            });
            if (!res.success || !res.token) {
                throw new Error(res.message || "Sai tên đăng nhập hoặc mật khẩu.");
            }
            state.token = res.token;
            state.userName = res.userName || $("username").value.trim();
            sessionStorage.setItem("soa_jwt_token", state.token);
            sessionStorage.setItem("soa_user_name", state.userName);
            showToast("Đăng nhập thành công.", "success");
            setAuthenticatedUI(true);
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            $("btnLogin").disabled = false;
        }
    });

    $("btnLogout").addEventListener("click", () => {
        state.token = "";
        state.userName = "";
        state.cart = [];
        sessionStorage.removeItem("soa_jwt_token");
        sessionStorage.removeItem("soa_user_name");
        setAuthenticatedUI(false);
        showToast("Đã đăng xuất.");
    });

    $("btnReloadProducts").addEventListener("click", loadProducts);
    $("btnReloadOrders").addEventListener("click", loadOrders);
    $("btnReloadAnalytics").addEventListener("click", loadAnalytics);
    $("productSearch").addEventListener("input", renderProducts);
    $("costRatio").addEventListener("input", renderCart);

    $("btnClearCart").addEventListener("click", () => {
        state.cart = [];
        renderCart();
        renderProducts();
    });

    $("btnStep2PlaceOrder").addEventListener("click", handlePlaceOrder);
    $("btnStep3Complete").addEventListener("click", () => handleCompleteOrder());
    $("btnStep4Report").addEventListener("click", () => handleGenerateReports());
    $("btnFullCheckout").addEventListener("click", handleFullCheckout);
    $("btnGoAnalytics").addEventListener("click", () => switchTab("tabAnalytics"));

    $("btnCloseModal").addEventListener("click", closeModal);
    $("modalBackdrop").addEventListener("click", closeModal);

    document.querySelectorAll(".nav-tab").forEach((btn) => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    document.querySelectorAll("[data-order-filter]").forEach((btn) => {
        btn.addEventListener("click", () => {
            state.orderFilter = btn.dataset.orderFilter;
            document.querySelectorAll("[data-order-filter]").forEach((b) =>
                b.classList.toggle("active", b.dataset.orderFilter === state.orderFilter));
            renderOrders();
        });
    });

    document.addEventListener("click", async (e) => {
        const addBtn = e.target.closest("[data-add-product]");
        if (addBtn) {
            addToCart(Number(addBtn.dataset.addProduct));
            return;
        }
        const decBtn = e.target.closest("[data-qty-dec]");
        if (decBtn) {
            changeCartQty(Number(decBtn.dataset.qtyDec), -1);
            return;
        }
        const incBtn = e.target.closest("[data-qty-inc]");
        if (incBtn) {
            changeCartQty(Number(incBtn.dataset.qtyInc), 1);
            return;
        }
        const completeBtn = e.target.closest("[data-complete-order]");
        if (completeBtn) {
            await handleCompleteOrder(Number(completeBtn.dataset.completeOrder));
            return;
        }
        const reportBtn = e.target.closest("[data-report-order]");
        if (reportBtn) {
            await handleGenerateReports(Number(reportBtn.dataset.reportOrder));
            return;
        }
        const viewOrderRep = e.target.closest("[data-view-order-report]");
        if (viewOrderRep) {
            try {
                const detail = await apiFetch(`/api/workflow/reports/orders/${Number(viewOrderRep.dataset.viewOrderReport)}`);
                openOrderReportModal(detail);
            } catch (err) {
                showToast(err.message, "error");
            }
            return;
        }
        const viewProdRep = e.target.closest("[data-view-product-report]");
        if (viewProdRep) {
            try {
                const detail = await apiFetch(`/api/workflow/reports/products/${Number(viewProdRep.dataset.viewProductReport)}`);
                openProductReportModal(detail);
            } catch (err) {
                showToast(err.message, "error");
            }
        }
    });

    setAuthenticatedUI(Boolean(state.token));
})();
