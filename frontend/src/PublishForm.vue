<script setup>
import { reactive, ref } from 'vue'
import { ImagePlus, X } from 'lucide-vue-next'
import { compress } from './api'
const props = defineProps({ account: Object, pending: Boolean, message: String })
const emit = defineEmits(['save'])
const form = reactive({
  title: '',
  author: '',
  category: '',
  quality: '',
  price: '',
  course: '',
  note: '',
  cover: '',
})
const error = ref(''),
  reading = ref(false)
async function image(e) {
  const file = e.target.files[0]
  if (!file) return
  e.target.value = ''
  reading.value = true
  error.value = ''
  try {
    form.cover = await compress(file)
  } catch (e) {
    error.value = e.message
  } finally {
    reading.value = false
  }
}
function submit(e) {
  error.value = ''
  for (const [key, title] of Object.entries({
    title: '书名',
    author: '作者',
    category: '分类',
    quality: '成色',
    price: '售价',
  })) {
    if (!form[key].trim()) {
      error.value = `请${['category', 'quality'].includes(key) ? '选择' : '填写'}${title}。`
      e.target.elements[key].focus()
      return
    }
  }
  if (!/^[0-9]{1,4}(\.[0-9]{1,2})?$/.test(form.price.trim()) || Number(form.price) <= 0) {
    error.value = '售价应在 0.01 至 9999.99 元之间，最多两位小数。'
    e.target.elements.price.focus()
    return
  }
  emit('save', { ...form })
}
</script>
<template>
  <h2 id="dialog-title">发布书籍</h2>
  <p>每次发布一本实物书。带 * 的信息为必填项。</p>
  <form class="fields" novalidate @submit.prevent="submit">
    <label
      >书名 *<input name="title" v-model="form.title" placeholder="输入完整书名" required maxlength="80"
    /></label>
    <label
      >作者 *<input name="author" v-model="form.author" placeholder="输入作者或编者" required maxlength="50"
    /></label>
    <label
      >分类 *<select name="category" v-model="form.category" required>
        <option value="" disabled>选择分类</option>
        <option v-for="c in account.categories" :key="c">{{ c }}</option>
      </select></label
    >
    <label
      >成色 *<select name="quality" v-model="form.quality" required>
        <option value="" disabled>选择成色</option>
        <option v-for="q in account.qualities" :key="q">{{ q }}</option>
      </select></label
    >
    <label
      >售价（元）*<input
        name="price"
        v-model="form.price"
        inputmode="decimal"
        maxlength="16"
        placeholder="0.01 至 9999.99"
        required
    /></label>
    <label>相关课程<input v-model="form.course" maxlength="50" placeholder="如 高等数学" /></label>
    <label class="span"
      >书籍描述<textarea
        v-model="form.note"
        rows="3"
        maxlength="500"
        placeholder="说说笔记、折痕或配套资料等情况"
      ></textarea>
    </label>
    <div class="upload span">
      <label class="pick"
        ><img v-if="form.cover" :src="form.cover" alt="封面预览" /><ImagePlus v-else :size="22" />
        <input type="file" aria-label="选择封面" accept="image/jpeg,image/webp,image/png" @change="image"
      /></label>
      <div>
        {{ reading ? '读取中…' : form.cover ? '更换封面' : '添加封面'
        }}<small>JPG、PNG 或 WebP，最多 10 MB</small>
      </div>
      <button v-if="form.cover" type="button" aria-label="移除封面" class="icon" @click="form.cover = ''">
        <X :size="16" />
      </button>
    </div>
    <div class="span submit">
      <div class="error" role="alert" v-if="error || message">{{ error || message }}</div>
      <button class="primary wide" :disabled="pending || reading">
        {{ pending ? '发布中…' : '确认发布' }}
      </button>
    </div>
  </form>
</template>
