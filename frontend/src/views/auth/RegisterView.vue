<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const form = reactive({
  phone: '',
  password: '',
  nickname: '',
  role: 'SENDER',
  senderType: 'INDIVIDUAL',
})
const error = ref('')
const submitting = ref(false)

async function onSubmit() {
  error.value = ''
  submitting.value = true
  try {
    const payload = {
      phone: form.phone.trim(),
      password: form.password,
      nickname: form.nickname.trim(),
      role: form.role,
    }
    if (form.role === 'SENDER') payload.senderType = form.senderType
    await auth.register(payload)
    await router.replace(auth.homePath)
  } catch (err) {
    error.value = err.message || '注册失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="card auth-card">
      <div class="auth-brand">
        Sudee <span class="brand-accent">速递</span>
      </div>
      <h1 class="auth-title">注册</h1>
      <p class="auth-desc">选择账号角色后即可开始使用，注册成功会自动登录。</p>

      <form class="form-stack" @submit.prevent="onSubmit">
        <div class="field">
          <span class="field-label">注册身份</span>
          <div class="choice-group" role="radiogroup" aria-label="注册身份">
            <label class="choice">
              <input v-model="form.role" type="radio" name="role" value="SENDER" />
              <span>寄件人</span>
            </label>
            <label class="choice">
              <input v-model="form.role" type="radio" name="role" value="RIDER" />
              <span>骑手</span>
            </label>
          </div>
        </div>

        <div v-if="form.role === 'SENDER'" class="field">
          <span class="field-label">寄件人类型</span>
          <div class="choice-group" role="radiogroup" aria-label="寄件人类型">
            <label class="choice">
              <input
                v-model="form.senderType"
                type="radio"
                name="senderType"
                value="INDIVIDUAL"
              />
              <span>个人寄件人</span>
            </label>
            <label class="choice">
              <input
                v-model="form.senderType"
                type="radio"
                name="senderType"
                value="MERCHANT"
              />
              <span>商户寄件人</span>
            </label>
          </div>
        </div>

        <p v-else class="alert alert-info">
          骑手注册后处于待审核状态，管理员审核通过后才能进入订单大厅抢单。
        </p>

        <div class="field">
          <label for="register-phone">手机号</label>
          <input
            id="register-phone"
            v-model="form.phone"
            class="input"
            type="tel"
            inputmode="numeric"
            autocomplete="tel"
            placeholder="请输入 11 位手机号"
            maxlength="11"
            required
          />
        </div>
        <div class="field">
          <label for="register-password">密码</label>
          <input
            id="register-password"
            v-model="form.password"
            class="input"
            type="password"
            autocomplete="new-password"
            placeholder="6–32 位密码"
            minlength="6"
            maxlength="32"
            required
          />
        </div>
        <div class="field">
          <label for="register-nickname">昵称</label>
          <input
            id="register-nickname"
            v-model="form.nickname"
            class="input"
            type="text"
            autocomplete="nickname"
            placeholder="1–50 个字符"
            maxlength="50"
            required
          />
        </div>

        <p v-if="error" class="alert alert-error" role="alert">{{ error }}</p>

        <button class="btn btn-primary btn-block" type="submit" :disabled="submitting">
          {{ submitting ? '注册中…' : '注册并登录' }}
        </button>
      </form>

      <p class="auth-switch">
        已有账号？
        <RouterLink :to="{ name: 'login' }">返回登录</RouterLink>
      </p>
    </div>
  </div>
</template>
