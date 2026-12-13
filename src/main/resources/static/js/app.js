(() => {
    const state = {
        token: sessionStorage.getItem("soa_jwt_token") || "",
        userName: sessionStorage.getItem("soa_user_name") || "",
        products: [],
        cart: [], // { productId, name, price, stock, quantity }
        activeOrder: null,
        activeFulfillment: null,
        traces: []
    };

    const $ = (id) => document.getElementById(id);

    function formatMoney(val) {
        const num = Number(val || 0);
        return new Intl.NumberFormat("vi-VN").format(Math.round(num)) + " ₫";
    }

    let toastTimer = null;
    function showToast(message, type = "info") {
        const toast = $("toast");
        toast.textContent = message;
        toast.className = "toast " + (type === "error" ? "error" : type === "success" ? "success" : "");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => toast.classList.add("hidden"), 4200);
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
            const msg = (data && data.message) ? data.message : `Lỗi HTTP ${res.status}`;
            throw new Error(msg);
        }
        return data;
    }

    async function checkHealth() {
        try {
            const res = await apiFetch("/api/workflow/health", { skipAuth: true });
            const statuses = (res && res.data) || {};
            document.querySelectorAll(".health-pill").forEach((pill) => {
                const key = pill.dataset.svc;
                const dot = pill.querySelector(".dot");
                const up = statuses[key] === "UP";
                dot.className = "dot " + (up ? "dot-up" : "dot-down");
            });
        } catch (err) {
            showToast("Không kiểm tra được trạng thái dịch vụ: " + err.message, "error");
        }
    }

    function setAuthenticatedUI(isAuth) {
        $("authSection").classList.toggle("hidden", isAuth);
        $("workspace").classList.toggle("hidden", !isAuth);
        $("userChip").classList.toggle("hidden", !isAuth);
        if (isAuth) {
            $("userChipName").textContent = state.userName || "admin";
            loadProducts();
            loadOrders();
            loadAnalytics();
        }
    }

    function setStepper(stepDoneMax, activeStep) {
        for (let i = 1; i <= 5; i++) {
            const el = $("st" + i);
            el.classList.remove("active", "done");
            if (i <= stepDoneMax) {
                el.classList.add("done");
            } else if (i === activeStep) {
                el.classList.add("active");
            }
        }
    }

    function appendTraces(entries) {
        if (!Array.isArray(entries) || entries.length === 0) return;
        state.traces.unshift(...entries.slice().reverse());
        renderTraces();
    }

    function renderTraces() {
        const container = $("traceList");
        if (state.traces.length === 0) {
            container.innerHTML = `<p class="muted">Các lời gọi API tới Product (8081), Order (8082), Reporting (8083) sẽ hiển thị trực tiếp tại đây.</p>`;
            return;
        }
        container.innerHTML = state.traces.map((t) => `
            <div class="trace-row">
                <strong>${escapeHtml(t.step || "")}</strong>
                <span>${escapeHtml(t.service || "")}</span>
                <span class="method-tag method-${escapeHtml(t.method || "GET")}">${escapeHtml(t.method || "")}</span>
                <code>${escapeHtml(t.endpoint || "")}</code>
                <span>${escapeHtml(t.status || "")}</span>
                <span>${escapeHtml(t.detail || "")}</span>
            </div>
        `).join("");
    }

    function escapeHtml(str) {
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    async function loadProducts() {
        try {
            const products = await apiFetch("/api/workflow/products");
            state.products = Array.isArray(products) ? products : [];
            renderProducts();
            appendTraces([{
                step: "Step 1",
                service: "Product Service (8081)",
                method: "GET",
                endpoint: "/products",
                status: "200 OK",
                detail: `Tải thành công ${state.products.length} sản phẩm`
            }]);
        } catch (err) {
            $("productGrid").innerHTML = `<p class="muted">Lỗi tải sản phẩm: ${escapeHtml(err.message)}</p>`;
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
            grid.innerHTML = `<p class="muted">Không tìm thấy sản phẩm phù hợp.</p>`;
            return;
        }
        grid.innerHTML = filtered.map((p) => {
            const outOfStock = !p.quantity || p.quantity <= 0;
            return `
                <div class="product-card">
                    <div>
                        <h3>#${p.id} — ${escapeHtml(p.name)}</h3>
                        <p class="product-desc">${escapeHtml(p.description || "Sản phẩm thuộc hệ thống SOA")}</p>
                    </div>
                    <div>
                        <div class="product-meta">
                            <span class="price">${formatMoney(p.price)}</span>
                            <span class="stock-badge ${outOfStock ? "out" : ""}">Kho: ${p.quantity ?? 0}</span>
                        </div>
                        <button class="btn btn-primary btn-sm" style="width:100%;margin-top:10px"
                                data-add-product="${p.id}" ${outOfStock ? "disabled" : ""}>
                            ${outOfStock ? "Hết hàng" : "+ Thêm vào giỏ"}
                        </button>
                    </div>
                </div>
            `;
        }).join("");
    }

    function addToCart(productId) {
        const product = state.products.find((p) => p.id === productId);
        if (!product || product.quantity <= 0) return;

        const existing = state.cart.find((c) => c.productId === productId);
        if (existing) {
            if (existing.quantity >= product.quantity) {
                showToast(`Sản phẩm '${product.name}' chỉ còn ${product.quantity} trong kho`, "error");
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
    }

    function renderCart() {
        const list = $("cartList");
        if (state.cart.length === 0) {
            list.innerHTML = `<p class="muted">Chưa có sản phẩm nào trong giỏ hàng. Hãy chọn sản phẩm ở cột bên trái.</p>`;
            $("cartSubtotal").textContent = "0 ₫";
            $("cartEstProfit").textContent = "0 ₫";
            return;
        }

        let subtotal = 0;
        list.innerHTML = state.cart.map((item) => {
            const lineTotal = item.price * item.quantity;
            subtotal += lineTotal;
            return `
                <div class="cart-row">
                    <div>
                        <strong>${escapeHtml(item.name)}</strong>
                        <div class="muted">${formatMoney(item.price)} / sp (Kho: ${item.stock})</div>
                    </div>
                    <input class="qty-input" type="number" min="1" max="${item.stock}"
                           value="${item.quantity}" data-qty-product="${item.productId}">
                    <strong>${formatMoney(lineTotal)}</strong>
                    <button class="link-btn" type="button" data-remove-product="${item.productId}">Xóa</button>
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
            throw new Error("Vui lòng nhập đầy đủ Tên khách hàng và Email");
        }
        if (state.cart.length === 0) {
            throw new Error("Giỏ hàng đang trống. Hãy chọn ít nhất 1 sản phẩm ở Bước 1.");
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

        const card = $("activeOrderCard");
        card.classList.remove("hidden");
        $("activeOrderTitle").textContent = `Đơn hàng #${order.id}`;

        const badge = $("activeOrderStatusBadge");
        badge.textContent = order.status;
        badge.className = "badge badge-" + (order.status || "pending");

        const fulfillmentHtml = state.activeFulfillment
            ? `<div><strong>Thanh toán:</strong> ${escapeHtml(state.activeFulfillment.paymentMethod)} (${escapeHtml(state.activeFulfillment.paymentTransactionId)})</div>
               <div><strong>Vận chuyển:</strong> ${escapeHtml(state.activeFulfillment.shippingProvider)} (${escapeHtml(state.activeFulfillment.trackingCode)})</div>`
            : `<div><strong>Thanh toán:</strong> Chờ xử lý (Bước 3)</div>
               <div><strong>Vận chuyển:</strong> Chờ xử lý (Bước 3)</div>`;

        $("activeOrderMeta").innerHTML = `
            <div><strong>Khách hàng:</strong> ${escapeHtml(order.customerName)}</div>
            <div><strong>Email:</strong> ${escapeHtml(order.customerEmail)}</div>
            <div><strong>Tổng tiền:</strong> ${formatMoney(order.totalAmount)}</div>
            <div><strong>Số mặt hàng:</strong> ${(order.items || []).length}</div>
            ${fulfillmentHtml}
        `;

        const isCompleted = order.status === "completed";
        $("btnStep3Complete").disabled = isCompleted;
        $("btnStep4Report").disabled = !isCompleted || reportDone;
        $("btnGoAnalytics").classList.toggle("hidden", !reportDone);
    }

    async function handleStep2PlaceOrder() {
        try {
            const payload = buildOrderPayload();
            $("btnStep2PlaceOrder").disabled = true;
            const res = await apiFetch("/api/workflow/orders", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            const data = res.data;
            state.activeFulfillment = null;
            appendTraces(data.apiTraces);
            renderActiveOrder(data.order, null, false);
            state.cart = [];
            renderCart();
            setStepper(2, 3);
            showToast(res.message, "success");
            await Promise.all([loadProducts(), loadOrders()]);
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            $("btnStep2PlaceOrder").disabled = false;
        }
    }

    async function handleStep3Complete(orderId) {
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
            const data = res.data;
            appendTraces(data.apiTraces);
            renderActiveOrder(data.order, data.fulfillment, false);
            setStepper(3, 4);
            showToast(res.message, "success");
            await loadOrders();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleStep4GenerateReports(orderId) {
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
            const data = res.data;
            appendTraces(data.apiTraces);
            renderActiveOrder(data.order, state.activeFulfillment, true);
            setStepper(5, 5);
            showToast(res.message, "success");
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
            const data = res.data;
            appendTraces(data.apiTraces);
            renderActiveOrder(data.order, data.fulfillment, true);
            state.cart = [];
            renderCart();
            setStepper(5, 5);
            showToast(res.message, "success");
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
            const tbody = $("ordersTableBody");
            if (!Array.isArray(orders) || orders.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" class="muted">Chưa có đơn hàng nào.</td></tr>`;
                return;
            }
            tbody.innerHTML = orders.map((o) => `
                <tr>
                    <td>#${o.id}</td>
                    <td>${escapeHtml(o.customerName)}</td>
                    <td>${escapeHtml(o.customerEmail)}</td>
                    <td>${(o.items || []).length}</td>
                    <td><strong>${formatMoney(o.totalAmount)}</strong></td>
                    <td><span class="badge badge-${escapeHtml(o.status)}">${escapeHtml(o.status)}</span></td>
                    <td>
                        ${o.status === "pending"
                            ? `<button class="btn btn-success btn-sm" data-complete-order="${o.id}">Hoàn tất (B3)</button>`
                            : ""}
                        ${o.status === "completed"
                            ? `<button class="btn btn-primary btn-sm" data-report-order="${o.id}">Tạo báo cáo (B4)</button>`
                            : ""}
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            $("ordersTableBody").innerHTML = `<tr><td colspan="7" class="muted">Lỗi tải đơn hàng: ${escapeHtml(err.message)}</td></tr>`;
        }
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
            $("kpiOrderCount").textContent = `${summary.totalOrderReports ?? 0} báo cáo đơn hàng`;
            $("kpiProductCount").textContent = `${summary.totalProductReports ?? 0} báo cáo sản phẩm`;

            const orderReports = summary.orderReports || [];
            $("orderReportsBody").innerHTML = orderReports.length === 0
                ? `<tr><td colspan="6" class="muted">Chưa có báo cáo đơn hàng nào.</td></tr>`
                : orderReports.map((r) => `
                    <tr>
                        <td>#${r.id}</td>
                        <td>#${r.order_id}</td>
                        <td>${formatMoney(r.total_revenue)}</td>
                        <td>${formatMoney(r.total_cost)}</td>
                        <td class="profit-text">${formatMoney(r.total_profit)}</td>
                        <td><button class="btn btn-secondary btn-sm" data-view-order-report="${r.id}">Xem</button></td>
                    </tr>
                `).join("");

            const productReports = summary.productReports || [];
            $("productReportsBody").innerHTML = productReports.length === 0
                ? `<tr><td colspan="7" class="muted">Chưa có báo cáo sản phẩm nào.</td></tr>`
                : productReports.map((r) => `
                    <tr>
                        <td>#${r.id}</td>
                        <td>#${r.product_id}</td>
                        <td>${r.total_sold ?? 0}</td>
                        <td>${r.stock_quantity ?? 0}</td>
                        <td>${formatMoney(r.revenue)}</td>
                        <td class="profit-text">${formatMoney(r.profit)}</td>
                        <td><button class="btn btn-secondary btn-sm" data-view-product-report="${r.id}">Xem</button></td>
                    </tr>
                `).join("");
        } catch (err) {
            showToast("Lỗi tải thống kê: " + err.message, "error");
        }
    }

    function openModal(title, data) {
        $("modalTitle").textContent = title;
        $("modalJson").textContent = JSON.stringify(data, null, 2);
        $("detailModal").classList.remove("hidden");
    }

    function closeModal() {
        $("detailModal").classList.add("hidden");
    }

    function switchTab(tabId) {
        document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t.dataset.tab === tabId));
        document.querySelectorAll(".tab-panel").forEach((p) => p.classList.toggle("active", p.id === tabId));
        if (tabId === "tabOrders") loadOrders();
        if (tabId === "tabAnalytics") loadAnalytics();
    }

    // Event bindings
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
                throw new Error(res.message || "Đăng nhập thất bại");
            }
            state.token = res.token;
            state.userName = res.userName || $("username").value.trim();
            sessionStorage.setItem("soa_jwt_token", state.token);
            sessionStorage.setItem("soa_user_name", state.userName);
            showToast("Đăng nhập thành công! Đã nhận JWT Token từ Auth Service (8080).", "success");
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

    $("btnRefreshHealth").addEventListener("click", checkHealth);
    $("btnReloadProducts").addEventListener("click", loadProducts);
    $("btnReloadOrders").addEventListener("click", loadOrders);
    $("btnReloadAnalytics").addEventListener("click", loadAnalytics);
    $("productSearch").addEventListener("input", renderProducts);
    $("costRatio").addEventListener("input", renderCart);

    $("btnClearCart").addEventListener("click", () => {
        state.cart = [];
        renderCart();
    });

    $("btnClearTrace").addEventListener("click", () => {
        state.traces = [];
        renderTraces();
    });

    $("btnStep2PlaceOrder").addEventListener("click", handleStep2PlaceOrder);
    $("btnStep3Complete").addEventListener("click", () => handleStep3Complete());
    $("btnStep4Report").addEventListener("click", () => handleStep4GenerateReports());
    $("btnFullCheckout").addEventListener("click", handleFullCheckout);
    $("btnGoAnalytics").addEventListener("click", () => switchTab("tabAnalytics"));

    $("btnCloseModal").addEventListener("click", closeModal);
    $("modalBackdrop").addEventListener("click", closeModal);

    document.querySelectorAll(".tab").forEach((btn) => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    document.addEventListener("click", async (e) => {
        const addBtn = e.target.closest("[data-add-product]");
        if (addBtn) {
            addToCart(Number(addBtn.dataset.addProduct));
            return;
        }
        const remBtn = e.target.closest("[data-remove-product]");
        if (remBtn) {
            const id = Number(remBtn.dataset.removeProduct);
            state.cart = state.cart.filter((i) => i.productId !== id);
            renderCart();
            return;
        }
        const completeBtn = e.target.closest("[data-complete-order]");
        if (completeBtn) {
            await handleStep3Complete(Number(completeBtn.dataset.completeOrder));
            return;
        }
        const reportBtn = e.target.closest("[data-report-order]");
        if (reportBtn) {
            await handleStep4GenerateReports(Number(reportBtn.dataset.reportOrder));
            return;
        }
        const viewOrderRep = e.target.closest("[data-view-order-report]");
        if (viewOrderRep) {
            try {
                const id = Number(viewOrderRep.dataset.viewOrderReport);
                const detail = await apiFetch(`/api/workflow/reports/orders/${id}`);
                openModal(`Chi tiết Báo cáo Đơn hàng #${id} (GET :8083/reports/orders/${id})`, detail);
            } catch (err) {
                showToast(err.message, "error");
            }
            return;
        }
        const viewProdRep = e.target.closest("[data-view-product-report]");
        if (viewProdRep) {
            try {
                const id = Number(viewProdRep.dataset.viewProductReport);
                const detail = await apiFetch(`/api/workflow/reports/products/${id}`);
                openModal(`Chi tiết Báo cáo Sản phẩm #${id} (GET :8083/reports/products/${id})`, detail);
            } catch (err) {
                showToast(err.message, "error");
            }
        }
    });

    document.addEventListener("change", (e) => {
        const qtyInput = e.target.closest("[data-qty-product]");
        if (!qtyInput) return;
        const id = Number(qtyInput.dataset.qtyProduct);
        const item = state.cart.find((c) => c.productId === id);
        if (!item) return;
        let val = parseInt(qtyInput.value, 10);
        if (isNaN(val) || val < 1) val = 1;
        if (val > item.stock) {
            val = item.stock;
            showToast(`Tối đa còn ${item.stock} sản phẩm trong kho`, "error");
        }
        item.quantity = val;
        renderCart();
    });

    // Init
    checkHealth();
    setAuthenticatedUI(Boolean(state.token));
})();
