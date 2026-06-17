const API_BASE = '/api';

const CATEGORIES = [
    'ELECTRONICS', 'CLOTHING', 'HOME', 'SPORTS', 'BOOKS', 'FOOD', 'OTHER'
];

const state = {
    products: [],
    cart: [],
    editingId: null
};

const elements = {
    tabs: document.querySelectorAll('.tab'),
    panels: document.querySelectorAll('.panel'),
    productsGrid: document.getElementById('products-grid'),
    searchInput: document.getElementById('search-input'),
    searchBtn: document.getElementById('search-btn'),
    clearSearchBtn: document.getElementById('clear-search-btn'),
    productForm: document.getElementById('product-form'),
    formTitle: document.getElementById('form-title'),
    productId: document.getElementById('product-id'),
    name: document.getElementById('name'),
    sku: document.getElementById('sku'),
    description: document.getElementById('description'),
    category: document.getElementById('category'),
    price: document.getElementById('price'),
    stock: document.getElementById('stock'),
    weightKg: document.getElementById('weightKg'),
    resetFormBtn: document.getElementById('reset-form-btn'),
    csvFile: document.getElementById('csv-file'),
    importBtn: document.getElementById('import-btn'),
    importResult: document.getElementById('import-result'),
    purchaseProducts: document.getElementById('purchase-products'),
    cartItems: document.getElementById('cart-items'),
    cartTotal: document.getElementById('cart-total'),
    customerEmail: document.getElementById('customer-email'),
    checkoutBtn: document.getElementById('checkout-btn'),
    purchaseResult: document.getElementById('purchase-result'),
    toast: document.getElementById('toast')
};

function showToast(message, isError = false) {
    elements.toast.textContent = message;
    elements.toast.classList.toggle('error', isError);
    elements.toast.classList.remove('hidden');
    setTimeout(() => elements.toast.classList.add('hidden'), 3000);
}

async function apiRequest(path, options = {}) {
    const response = await fetch(`${API_BASE}${path}`, {
        headers: {
            'Accept': 'application/json',
            ...(options.body && !(options.body instanceof FormData)
                ? { 'Content-Type': 'application/json' }
                : {})
        },
        ...options
    });

    if (!response.ok) {
        let message = `Request failed (${response.status})`;
        try {
            const error = await response.json();
            message = error.message || message;
        } catch (e) {
        }
        throw new Error(message);
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}

function populateCategories() {
    elements.category.innerHTML = CATEGORIES
        .map(category => `<option value="${category}">${category}</option>`)
        .join('');
}

function switchTab(tabName) {
    elements.tabs.forEach(tab => tab.classList.toggle('active', tab.dataset.tab === tabName));
    elements.panels.forEach(panel => panel.classList.toggle('active', panel.id === `${tabName}-panel`));

    if (tabName === 'purchase') {
        renderPurchaseProducts();
        renderCart();
    }
}

function formatMoney(value) {
    return Number(value).toFixed(2);
}

function renderProducts(products) {
    if (!products.length) {
        elements.productsGrid.innerHTML = '<p>No products found.</p>';
        return;
    }

    elements.productsGrid.innerHTML = products.map(product => `
        <article class="product-card">
            <h3>${escapeHtml(product.name)}</h3>
            <div class="product-meta">
                SKU: ${escapeHtml(product.sku)}<br>
                Category: ${product.category}<br>
                Stock: ${product.stock}
            </div>
            <p>${escapeHtml(product.description || '')}</p>
            <div class="product-price">$${formatMoney(product.price)}</div>
            <div class="card-actions">
                <button class="btn btn-secondary" data-action="edit" data-id="${product.id}">Edit</button>
                <button class="btn btn-danger" data-action="delete" data-id="${product.id}">Delete</button>
            </div>
        </article>
    `).join('');
}

function renderPurchaseProducts() {
    elements.purchaseProducts.innerHTML = state.products.map(product => `
        <div class="purchase-item">
            <div>
                <strong>${escapeHtml(product.name)}</strong><br>
                <span class="product-meta">$${formatMoney(product.price)} | Stock: ${product.stock}</span>
            </div>
            <button class="btn btn-primary" data-action="add-cart" data-id="${product.id}">Add</button>
        </div>
    `).join('');
}

function renderCart() {
    if (!state.cart.length) {
        elements.cartItems.innerHTML = '<p>Cart is empty.</p>';
        elements.cartTotal.textContent = '0.00';
        elements.checkoutBtn.disabled = true;
        return;
    }

    let total = 0;
    elements.cartItems.innerHTML = state.cart.map(item => {
        const product = state.products.find(p => p.id === item.productId);
        const lineTotal = product.price * item.quantity;
        total += lineTotal;
        return `
            <div class="cart-item">
                <div>
                    <strong>${escapeHtml(product.name)}</strong><br>
                    <span class="product-meta">$${formatMoney(product.price)} x ${item.quantity}</span>
                </div>
                <div class="card-actions">
                    <button class="btn btn-secondary" data-action="dec-cart" data-id="${product.id}">-</button>
                    <button class="btn btn-secondary" data-action="inc-cart" data-id="${product.id}">+</button>
                    <button class="btn btn-danger" data-action="remove-cart" data-id="${product.id}">Remove</button>
                </div>
            </div>
        `;
    }).join('');

    elements.cartTotal.textContent = formatMoney(total);
    elements.checkoutBtn.disabled = false;
}

function escapeHtml(value) {
    return String(value)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

async function loadProducts(query = '') {
    const path = query ? `/products?q=${encodeURIComponent(query)}` : '/products';
    state.products = await apiRequest(path);
    renderProducts(state.products);
}

function resetForm() {
    state.editingId = null;
    elements.formTitle.textContent = 'Add Product';
    elements.productForm.reset();
    elements.productId.value = '';
}

function fillForm(product) {
    state.editingId = product.id;
    elements.formTitle.textContent = 'Edit Product';
    elements.productId.value = product.id;
    elements.name.value = product.name;
    elements.sku.value = product.sku;
    elements.description.value = product.description || '';
    elements.category.value = product.category;
    elements.price.value = product.price;
    elements.stock.value = product.stock;
    elements.weightKg.value = product.weightKg ?? '';
    switchTab('manage');
}

async function saveProduct(event) {
    event.preventDefault();

    const payload = {
        name: elements.name.value.trim(),
        sku: elements.sku.value.trim(),
        description: elements.description.value.trim(),
        category: elements.category.value,
        price: Number(elements.price.value),
        stock: Number(elements.stock.value),
        weightKg: elements.weightKg.value ? Number(elements.weightKg.value) : null
    };

    if (state.editingId) {
        await apiRequest(`/products/${state.editingId}`, {
            method: 'PUT',
            body: JSON.stringify(payload)
        });
        showToast('Product updated');
    } else {
        await apiRequest('/products', {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        showToast('Product created');
    }

    resetForm();
    await loadProducts(elements.searchInput.value.trim());
}

async function deleteProduct(id) {
    if (!confirm('Delete this product?')) {
        return;
    }
    await apiRequest(`/products/${id}`, { method: 'DELETE' });
    showToast('Product deleted');
    await loadProducts(elements.searchInput.value.trim());
}

async function importCsv() {
    const file = elements.csvFile.files[0];
    if (!file) {
        showToast('Select a CSV file first', true);
        return;
    }

    const formData = new FormData();
    formData.append('file', file);

    const result = await apiRequest('/products/import', {
        method: 'POST',
        body: formData
    });

    elements.importResult.textContent = JSON.stringify(result, null, 2);
    showToast('CSV import completed');
    await loadProducts();
}

function addToCart(productId) {
    const product = state.products.find(p => p.id === productId);
    if (!product || product.stock < 1) {
        showToast('Product out of stock', true);
        return;
    }

    const existing = state.cart.find(item => item.productId === productId);
    if (existing) {
        if (existing.quantity >= product.stock) {
            showToast('Cannot exceed available stock', true);
            return;
        }
        existing.quantity += 1;
    } else {
        state.cart.push({ productId, quantity: 1 });
    }

    renderCart();
}

function updateCartQuantity(productId, delta) {
    const item = state.cart.find(c => c.productId === productId);
    const product = state.products.find(p => p.id === productId);
    if (!item || !product) {
        return;
    }

    const nextQuantity = item.quantity + delta;
    if (nextQuantity <= 0) {
        state.cart = state.cart.filter(c => c.productId !== productId);
    } else if (nextQuantity > product.stock) {
        showToast('Cannot exceed available stock', true);
        return;
    } else {
        item.quantity = nextQuantity;
    }

    renderCart();
}

function removeFromCart(productId) {
    state.cart = state.cart.filter(item => item.productId !== productId);
    renderCart();
}

async function checkout() {
    if (!state.cart.length) {
        return;
    }

    const email = elements.customerEmail.value.trim();
    if (!email) {
        showToast('Customer email is required', true);
        return;
    }

    const payload = {
        customerEmail: email,
        items: state.cart.map(item => ({
            productId: item.productId,
            quantity: item.quantity
        }))
    };

    const result = await apiRequest('/purchases', {
        method: 'POST',
        body: JSON.stringify(payload)
    });

    elements.purchaseResult.textContent = JSON.stringify(result, null, 2);
    state.cart = [];
    renderCart();
    showToast('Purchase completed');
    await loadProducts(elements.searchInput.value.trim());
}

function bindEvents() {
    elements.tabs.forEach(tab => {
        tab.addEventListener('click', () => switchTab(tab.dataset.tab));
    });

    elements.searchBtn.addEventListener('click', () => loadProducts(elements.searchInput.value.trim()));
    elements.clearSearchBtn.addEventListener('click', () => {
        elements.searchInput.value = '';
        loadProducts();
    });
    elements.searchInput.addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            loadProducts(elements.searchInput.value.trim());
        }
    });

    elements.productForm.addEventListener('submit', saveProduct);
    elements.resetFormBtn.addEventListener('click', resetForm);
    elements.importBtn.addEventListener('click', importCsv);
    elements.checkoutBtn.addEventListener('click', checkout);

    elements.productsGrid.addEventListener('click', event => {
        const button = event.target.closest('button');
        if (!button) {
            return;
        }
        const id = Number(button.dataset.id);
        if (button.dataset.action === 'edit') {
            const product = state.products.find(p => p.id === id);
            fillForm(product);
        }
        if (button.dataset.action === 'delete') {
            deleteProduct(id);
        }
    });

    elements.purchaseProducts.addEventListener('click', event => {
        const button = event.target.closest('button[data-action="add-cart"]');
        if (button) {
            addToCart(Number(button.dataset.id));
        }
    });

    elements.cartItems.addEventListener('click', event => {
        const button = event.target.closest('button');
        if (!button) {
            return;
        }
        const id = Number(button.dataset.id);
        if (button.dataset.action === 'inc-cart') {
            updateCartQuantity(id, 1);
        }
        if (button.dataset.action === 'dec-cart') {
            updateCartQuantity(id, -1);
        }
        if (button.dataset.action === 'remove-cart') {
            removeFromCart(id);
        }
    });
}

async function init() {
    populateCategories();
    bindEvents();
    await loadProducts();
}

init();
