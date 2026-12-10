const token = localStorage.getItem('token');
if (!token) location.replace('/');
const auth = {'Authorization': 'Bearer ' + token};
const money = (c) => '$' + (c / 100).toFixed(2);

async function api(path, opts = {}) {
  const res = await fetch(path, {...opts, headers: {...auth, 'Content-Type': 'application/json', ...(opts.headers || {})}});
  if (res.status === 401) { localStorage.removeItem('token'); location.replace('/'); }
  return res;
}

function renderCart(cart) {
  const list = document.getElementById('cart-items');
  list.innerHTML = '';
  let count = 0;
  for (const item of cart.items) {
    count += item.qty;
    const li = document.createElement('li');
    li.dataset.testid = 'cart-item-' + item.productId;
    li.innerHTML = `<span class="name"></span> × <span class="qty">${item.qty}</span> = <span class="line">${money(item.lineTotalCents)}</span> <button>Remove</button>`;
    li.querySelector('.name').textContent = item.name;
    li.querySelector('button').addEventListener('click', async () => {
      await api('/api/cart/' + item.productId, {method: 'DELETE'});
      await loadCart();
    });
    list.appendChild(li);
  }
  document.querySelector('[data-testid=cart-count]').textContent = count;
  document.querySelector('[data-testid=cart-total]').textContent = money(cart.totalCents);
}

async function loadCart() { renderCart(await (await api('/api/cart')).json()); }

async function init() {
  const products = await (await fetch('/api/products')).json();
  const box = document.getElementById('products');
  for (const p of products) {
    const card = document.createElement('article');
    card.dataset.testid = 'product-' + p.id;
    card.innerHTML = `<h3></h3><p class="price">${money(p.priceCents)}</p><button>Add to cart</button>`;
    card.querySelector('h3').textContent = p.name;
    card.querySelector('button').addEventListener('click', async () => {
      const err = document.getElementById('cart-error');
      const res = await api('/api/cart', {method: 'POST', body: JSON.stringify({productId: p.id, qty: 1})});
      const body = await res.json();
      if (!res.ok) { err.textContent = body.error; err.hidden = false; return; }
      err.hidden = true;
      renderCart(body);
    });
    box.appendChild(card);
  }
  await loadCart();
}

document.getElementById('logout').addEventListener('click', () => { localStorage.removeItem('token'); location.href = '/'; });
init();
