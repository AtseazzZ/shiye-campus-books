<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import {
  Search,
  Plus,
  X,
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  LibraryBig,
  LayoutGrid,
  GraduationCap,
  NotebookPen,
  Feather,
  Landmark,
  Palette,
  Ellipsis,
  ArrowDownWideNarrow,
  CircleCheck,
  ReceiptText,
  AlertCircle,
  RefreshCw,
  ArrowRight,
  LoaderCircle,
} from 'lucide-vue-next'
import { api, money, date, nick, tint } from './api'
import BookCover from './BookCover.vue'
import PublishForm from './PublishForm.vue'

const account = reactive({ userId: null, users: [], categories: [], qualities: [] })
const user = computed(() => account.users.find((u) => u.id === account.userId))
const views = [
  ['market', '书籍市集'],
  ['mine', '我的发布'],
  ['orders', '我的订单'],
]
const categoryIcons = [LayoutGrid, GraduationCap, NotebookPen, Feather, Landmark, Palette, Ellipsis]
const view = ref('market'),
  menu = ref(false),
  menuEl = ref(null)
const strip = ref(null),
  leftHidden = ref(false),
  rightHidden = ref(false)
const input = ref(''),
  filters = reactive({ q: '', category: '', status: 'all', sort: 'new', page: 1 })
const list = ref([]),
  total = ref(0),
  orders = ref([]),
  orderTab = ref('全部')
const pages = computed(() => Math.max(1, Math.ceil(total.value / 15)))
const shown = computed(() =>
  orders.value.filter(
    (o) => orderTab.value === '全部' || (o.cancelledAt ? '已取消' : '预留中') === orderTab.value,
  ),
)
const busy = ref(false),
  pending = ref(false),
  err = ref(''),
  notice = ref('')
const modal = ref(null),
  mode = ref(''),
  picked = ref(null),
  chosen = ref(null),
  msg = ref('')
const own = computed(() => picked.value?.seller.id === account.userId)
const activeFilter = computed(() => filters.q || filters.category || filters.status !== 'all')
let requestNo = 0,
  timer
function notify(text) {
  clearTimeout(timer)
  notice.value = text
  timer = setTimeout(() => (notice.value = ''), 3300)
}
async function load() {
  const current = ++requestNo
  busy.value = true
  err.value = ''
  try {
    if (!user.value) Object.assign(account, await api('session'))
    const data =
      view.value === 'orders'
        ? await api('orders')
        : await api('books?' + new URLSearchParams({ ...filters, mine: view.value === 'mine' }))
    if (current !== requestNo) return
    if (view.value === 'orders') orders.value = data
    else {
      list.value = data.items
      total.value = data.total
    }
  } catch (e) {
    if (current === requestNo) err.value = e.status === 401 ? '会话已过期，请刷新页面重新进入。' : e.message
  } finally {
    if (current === requestNo) busy.value = false
    nextTick(measureStrip)
  }
}
function measureStrip() {
  const bar = strip.value
  if (!bar) return
  leftHidden.value = bar.scrollLeft > 2
  rightHidden.value = bar.scrollWidth - bar.clientWidth - bar.scrollLeft > 2
}
function slide(dir) {
  strip.value?.scrollBy({ left: dir * strip.value.clientWidth * 0.7, behavior: 'smooth' })
}
function category(c, e) {
  e.currentTarget.scrollIntoView({ block: 'nearest', inline: 'center', behavior: 'smooth' })
  filter({ category: c })
}
function clearSearch() {
  input.value = ''
  filter({ q: '' })
}
function filter(changes = {}) {
  Object.assign(filters, { page: 1 }, changes)
  load()
}
function clear() {
  strip.value?.scrollTo(0, 0)
  input.value = ''
  filter({ q: '', category: '', status: 'all', sort: 'new' })
}
function navigate(tab) {
  close()
  view.value = tab
  menu.value = false
  orderTab.value = '全部'
  clear()
  window.scrollTo(0, 0)
}
async function switchTo(id) {
  if (pending.value) return
  menu.value = false
  pending.value = true
  try {
    Object.assign(account, await api('session', { userId: id }))
    navigate(view.value)
    notify(`已切换至${user.value.name}的账号`)
  } catch (e) {
    notify(e.message)
  } finally {
    pending.value = false
  }
}
function go(page) {
  filter({ page })
  document.querySelector('#catalog')?.scrollIntoView({ block: 'start' })
}
function closeMenu(e) {
  if (!menuEl.value?.contains(e.target)) menu.value = false
}
function onKey(e) {
  if (e.key === 'Escape') menu.value = false
}
async function open(kind) {
  msg.value = ''
  mode.value = kind
  menu.value = false
  await nextTick()
  modal.value?.showModal()
}
function close() {
  modal.value?.close()
  mode.value = ''
  msg.value = ''
  picked.value = null
  chosen.value = null
}
async function detail(book) {
  picked.value = book
  pending.value = true
  open('detail')
  try {
    const latest = await api(`books/${book.id}`)
    if (picked.value?.id === book.id) {
      picked.value = latest
      if (book.available !== latest.available || book.reservedByMe !== latest.reservedByMe) load()
    }
  } catch (e) {
    msg.value = e.message
  } finally {
    pending.value = false
  }
}
function askCancel(order) {
  chosen.value = order
  open('cancel')
}
async function act(action, draft) {
  if (pending.value) return
  pending.value = true
  msg.value = ''
  try {
    if (action === 'publish') {
      await api('books', draft, account.userId)
      navigate('mine')
      notify('发布成功，书籍已在市集上架。')
    } else if (action === 'cancel') {
      await api(`orders/${chosen.value.id}/cancel`, {}, account.userId)
      close()
      await load()
      notify('订单已取消，历史记录已保留。')
    } else {
      const order = await api(`books/${picked.value.id}/orders`, {}, account.userId)
      picked.value = order.book
      chosen.value = order
      mode.value = 'success'
      await load()
    }
  } catch (e) {
    msg.value = e.message
    if (action !== 'publish') {
      if (picked.value) picked.value = await api(`books/${picked.value.id}`).catch(() => picked.value)
      await load()
    }
  } finally {
    pending.value = false
  }
}
async function resume() {
  if (document.hidden || busy.value || pending.value) return
  try {
    const info = await api('session')
    if (info.userId !== account.userId) {
      if (mode.value) {
        msg.value = '另一个标签页切换了账号。请先保存填写内容，刷新页面后再操作。'
        return
      }
      Object.assign(account, info)
      navigate(view.value)
      notify(`当前账号已切换为${user.value.name}`)
    } else if (!mode.value) load()
  } catch (e) {
    err.value = e.message
  }
}
onMounted(() => {
  window.addEventListener('resize', measureStrip)
  load()
  document.addEventListener('click', closeMenu)
  document.addEventListener('keydown', onKey)
  document.addEventListener('visibilitychange', resume)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', measureStrip)
  clearTimeout(timer)
  document.removeEventListener('click', closeMenu)
  document.removeEventListener('keydown', onKey)
  document.removeEventListener('visibilitychange', resume)
})
</script>

<template>
  <header>
    <div class="wrap bar">
      <button class="brand" @click="navigate('market')"><img src="/logo.svg" alt="" />拾页</button>
      <nav>
        <button
          v-for="[key, label] in views"
          :key="key"
          :class="{ active: view === key }"
          @click="navigate(key)"
        >
          {{ label }}
        </button>
      </nav>
      <div class="tools">
        <button class="primary" :disabled="!user || pending" @click="open('publish')">
          <Plus :size="19" />发布书籍
        </button>
        <div class="account" ref="menuEl">
          <button
            class="user"
            :disabled="pending"
            @click="menu = !menu"
            :aria-expanded="menu"
            aria-label="切换测试账号"
          >
            <b class="avatar" :style="{ background: tint(user) }">{{ nick(user) }}</b
            >{{ user?.name }}<ChevronDown :size="16" />
          </button>
          <section v-if="menu" class="popover">
            <p>切换测试账号</p>
            <button v-for="u in account.users" :key="u.id" @click="switchTo(u.id)">
              <b class="avatar" :style="{ background: tint(u) }">{{ nick(u) }}</b
              >{{ u.name }}<Check v-if="user?.id === u.id" :size="16" />
            </button>
          </section>
        </div>
      </div>
    </div>
  </header>
  <main class="wrap">
    <section v-if="view === 'market'" class="hero">
      <img src="/campus.svg" class="hero-art" alt="" />
      <div class="hero-copy">
        <h1>校园二手书市集</h1>
        <p>让读过的好书，遇见下一位同学。</p>
        <form class="search" @submit.prevent="filter({ q: input.trim() })">
          <Search :size="21" />
          <input
            aria-label="搜索书名、作者或课程"
            v-model="input"
            maxlength="80"
            placeholder="搜索书名、作者或课程"
          />
          <button
            v-if="input || filters.q"
            type="button"
            class="icon"
            aria-label="清空搜索"
            @click="clearSearch"
          >
            <X :size="16" />
          </button>
          <button class="primary">搜索</button>
        </form>
      </div>
    </section>
    <section v-else class="heading">
      <h1>{{ view === 'mine' ? '我的发布' : '我的订单' }}</h1>
      <p>
        {{
          view === 'mine'
            ? '在这里查看你发布的书籍及当前预留状态。'
            : '下单仅代表预留意向。平台不处理付款和交付，取消后仍可查阅原订单。'
        }}
      </p>
    </section>
    <template v-if="view !== 'orders'">
      <div class="strip" id="catalog">
        <button v-if="leftHidden" class="edge left" aria-label="查看前面的分类" @click="slide(-1)">
          <ChevronLeft :size="17" />
        </button>
        <section ref="strip" @scroll="measureStrip" class="categories" aria-label="书籍分类">
          <button
            v-for="(c, i) in ['', ...account.categories]"
            :key="c"
            :class="{ active: c === filters.category }"
            @click="category(c, $event)"
          >
            <component :is="categoryIcons[i]" :size="17" />{{ c || '全部书籍' }}
          </button>
        </section>
        <button v-if="rightHidden" class="edge right" aria-label="查看更多分类" @click="slide(1)">
          <ChevronRight :size="17" />
        </button>
      </div>
      <div class="results">
        <div>
          <strong v-if="filters.q">“{{ filters.q }}”</strong>共 <b>{{ total }}</b> 本书
        </div>
        <div class="options">
          <button
            class="switch"
            role="switch"
            :aria-checked="filters.status === 'available'"
            @click="filter({ status: filters.status === 'all' ? 'available' : 'all' })"
          >
            <i />只看可售
          </button>
          <label class="sort"
            ><ArrowDownWideNarrow :size="17" /><select
              aria-label="排序"
              v-model="filters.sort"
              @change="filter()"
            >
              <option value="new">最新发布</option>
              <option value="low">价格升序</option>
              <option value="high">价格降序</option></select
            ><ChevronDown :size="14"
          /></label>
        </div>
      </div>
    </template>
    <div class="categories" v-else>
      <button
        v-for="tab in ['全部', '预留中', '已取消']"
        :key="tab"
        :class="{ active: tab === orderTab }"
        @click="orderTab = tab"
      >
        {{ tab }}
      </button>
    </div>
    <section v-if="err" class="empty">
      <AlertCircle />
      <p>{{ err }}</p>
      <button class="plain" @click="load"><RefreshCw :size="16" />重新加载</button>
    </section>
    <section v-else-if="busy" class="empty"><LoaderCircle class="spin" />正在加载…</section>
    <template v-else-if="view !== 'orders'">
      <div v-if="!list.length" class="empty">
        <LibraryBig />
        <p>{{ activeFilter ? '没有找到符合条件的书籍' : '你还没有发布书籍' }}</p>
        <button class="plain" @click="activeFilter ? clear() : open('publish')">
          {{ activeFilter ? '清空筛选' : '发布书籍' }}
        </button>
      </div>
      <div v-else class="grid">
        <button v-for="book in list" :key="book.id" class="card" @click="detail(book)">
          <BookCover :book="book"
            ><span class="badge" :class="{ reserved: !book.available, personal: book.reservedByMe }">{{
              book.available ? '可售' : book.reservedByMe ? '我已预留' : '已预留'
            }}</span></BookCover
          >
          <div class="meta">
            <h3 :title="book.title">{{ book.title }}</h3>
            <p>{{ book.author }}<span class="divider" />{{ book.quality }}</p>
            <div class="bottom">
              <strong class="price"><small>¥</small>{{ money(book.price) }}</strong
              ><span class="seller"
                ><b class="avatar" :style="{ background: tint(book.seller) }">{{ nick(book.seller) }}</b
                >{{ book.seller.id === account.userId ? '我' : book.seller.name }}</span
              >
            </div>
          </div>
        </button>
      </div>
      <div class="pages" v-if="pages > 1">
        <button aria-label="上一页" :disabled="filters.page === 1" @click="go(filters.page - 1)">
          <ChevronLeft :size="17" /></button
        >{{ filters.page }} / {{ pages
        }}<button aria-label="下一页" :disabled="filters.page === pages" @click="go(filters.page + 1)">
          <ChevronRight :size="17" />
        </button>
      </div>
    </template>
    <template v-else>
      <div v-if="!shown.length" class="empty">
        <ReceiptText />暂无{{ orderTab === '全部' ? '' : orderTab }}订单<button
          class="plain"
          @click="navigate('market')"
        >
          去逛市集
        </button>
      </div>
      <article class="order" v-for="o in shown" :key="o.id">
        <button class="thumb" aria-label="查看书籍" @click="detail(o.book)">
          <BookCover :book="o.book" />
        </button>
        <div class="order-text">
          <small>订单 #{{ o.id }} · {{ date(o.placedAt) }}</small>
          <h3>
            <button @click="detail(o.book)">{{ o.book.title }}</button>
          </h3>
          <p>{{ o.book.author }} · 卖家 {{ o.book.seller.name }}</p>
          <small v-if="o.cancelledAt">取消于 {{ date(o.cancelledAt) }}</small>
        </div>
        <strong class="price"><small>¥</small>{{ money(o.book.price) }}</strong>
        <div class="order-state">
          <b :class="{ muted: o.cancelledAt }">{{ o.cancelledAt ? '已取消' : '预留中' }}</b>
          <button class="plain" v-if="!o.cancelledAt" @click="askCancel(o)">取消订单</button
          ><button v-else class="plain" @click="detail(o.book)">查看书籍</button>
        </div>
      </article>
    </template>
  </main>
  <footer class="wrap"><img src="/logo.svg" alt="" />拾页 · 校园二手书市集</footer>
  <dialog
    ref="modal"
    :class="mode"
    aria-labelledby="dialog-title"
    @cancel.prevent="!pending && close()"
    @click.self="!pending && mode !== 'publish' && close()"
  >
    <div v-if="mode" class="panel">
      <button class="icon close" aria-label="关闭" :disabled="pending" @click="close">
        <X :size="21" />
      </button>
      <PublishForm
        v-if="mode === 'publish'"
        :pending="pending"
        :account="account"
        :message="msg"
        @save="act('publish', $event)"
      />
      <div v-if="mode === 'detail' && picked" class="details">
        <BookCover :book="picked" />
        <div class="info">
          <span class="tag">{{ picked.category }}</span>
          <h2 id="dialog-title">{{ picked.title }}</h2>
          <p>{{ picked.author }} · {{ picked.quality }}</p>
          <strong class="price"><small>¥</small>{{ money(picked.price) }}</strong>
          <p v-if="picked.course">相关课程　{{ picked.course }}</p>
          <p class="note" v-if="picked.note">{{ picked.note }}</p>
          <div class="seller">
            <b class="avatar" :style="{ background: tint(picked.seller) }">{{ nick(picked.seller) }}</b
            >{{ picked.seller.name }} · {{ date(picked.publishedAt) }} 发布
          </div>
          <p v-if="msg" class="error" role="alert">{{ msg }}</p>
          <button v-if="picked.reservedByMe" class="primary wide" @click="navigate('orders')">
            查看我的订单 <ArrowRight :size="17" />
          </button>
          <button
            v-else
            class="primary wide"
            :disabled="!picked.available || own || pending"
            @click="act('reserve')"
          >
            {{ !picked.available ? '已被预留' : own ? '自己发布的书籍' : pending ? '请稍候…' : '下单预留' }}
          </button>
          <small v-if="picked.available && !own">下单仅预留这本书，无需付款。</small>
        </div>
      </div>
      <section class="confirm" v-if="mode === 'cancel' && chosen">
        <h2 id="dialog-title">确认取消订单？</h2>
        <p>
          取消后，《{{ chosen.book.title }}》将重新可售，其他同学可以预留。订单 #{{
            chosen.id
          }}
          仍会保留在历史记录中。
        </p>
        <p v-if="msg" role="alert" class="error">{{ msg }}</p>
        <div class="choices">
          <button class="plain" :disabled="pending" @click="close">保留订单</button
          ><button class="primary danger" :disabled="pending" @click="act('cancel')">确认取消</button>
        </div>
      </section>
      <section class="confirm success" v-if="mode === 'success' && chosen">
        <CircleCheck :size="44" />
        <h2 id="dialog-title">预留成功</h2>
        <p>
          你已预留《{{
            chosen.book.title
          }}》。本次操作只记录预留意向，平台不处理付款和交付。你可以在“我的订单”中取消。
        </p>
        <small>订单 #{{ chosen.id }} · {{ date(chosen.placedAt) }}</small>
        <div class="choices">
          <button class="plain" @click="close">继续浏览</button
          ><button class="primary" @click="navigate('orders')">查看订单</button>
        </div>
      </section>
    </div>
  </dialog>
  <div v-if="notice" role="status" class="toast">{{ notice }}</div>
</template>

