<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { safeRedirectPath } from '@/utils/role'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const form = reactive({
  phone: '',
  password: '',
})
const error = ref('')
const submitting = ref(false)

async function onSubmit() {
  error.value = ''
  submitting.value = true
  try {
    await auth.login({
      phone: form.phone.trim(),
      password: form.password,
    })
    const redirect = safeRedirectPath(route.query.redirect)
    await router.replace(redirect || auth.homePath)
  } catch (err) {
    error.value = err.message || '登录失败，请稍后重试'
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
      <h1 class="auth-title">登录</h1>
      <p class="auth-desc">登录后即可发布配送需求、查看订单进度。</p>

      <form class="form-stack" @submit.prevent="onSubmit">
        <div class="field">
          <label for="login-phone">手机号</label>
          <input
            id="login-phone"
            v-model="form.phone"
            class="input"
            type="tel"
            inputmode="numeric"
            autocomplete="username"
            placeholder="请输入 11 位手机号"
            maxlength="11"
            required
          />
        </div>
        <div class="field">
          <label for="login-password">密码</label>
          <input
            id="login-password"
            v-model="form.password"
            class="input"
            type="password"
            autocomplete="current-password"
            placeholder="6–32 位密码"
            maxlength="32"
            required
          />
        </div>

        <p v-if="error" class="alert alert-error" role="alert">{{ error }}</p>

        <button class="btn btn-primary btn-block" type="submit" :disabled="submitting">
          {{ submitting ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="auth-switch">
        还没有账号？
        <RouterLink :to="{ name: 'register' }">立即注册</RouterLink>
      </p>

      <div class="auth-demo">
        <div>演示账号（密码均为 123456）：</div>
        <div>个人寄件人 13800000001 · 商户寄件人 13800000002</div>
        <div>已通过骑手 13800000003 · 待审核骑手 13800000004</div>
        <div>管理员 13800000000</div>
      </div>
    </div>
  </div>
</template>
