<template>
  <main class="login-page">
    <section class="login-hero" aria-label="平台介绍">
      <div class="login-hero-copy">
        <div class="login-mark">企</div>
        <h1>经营有据，<br />协同有序。</h1>
        <p>
          客户、项目、采购、库存、财务与办公流程，在同一套数据里流转。
          从一张合同到一笔回款，每一步都有出处。
        </p>
      </div>
      <div class="login-hero-foot">
        <span>企业管理系统</span>
        <span>统一业务与经营管理</span>
        <span>2026</span>
      </div>
    </section>

    <section class="login-panel">
      <div class="login-panel-inner">
        <div class="login-heading">
          <h2>{{ mfaRequired ? "两步验证" : "登录" }}</h2>
          <p>
            {{
              mfaRequired
                ? "请输入验证器中的动态验证码，或使用一个恢复码。"
                : "使用企业账号进入管理系统。"
            }}
          </p>
        </div>

        <a-alert
          v-if="errorMessage"
          type="warning"
          show-icon
          :message="errorMessage"
        />

        <a-form :model="formState" layout="vertical" @finish="handleLogin">
          <a-form-item
            label="账号"
            name="username"
            :rules="[{ required: true, message: '请输入账号' }]"
          >
            <a-input
              v-model:value="formState.username"
              size="large"
              autocomplete="username"
            />
          </a-form-item>
          <a-form-item
            label="密码"
            name="password"
            :rules="[{ required: true, message: '请输入密码' }]"
          >
            <a-input-password
              v-model:value="formState.password"
              size="large"
              autocomplete="current-password"
            />
          </a-form-item>
          <a-form-item>
            <a-checkbox v-model:checked="rememberMe">记住用户名</a-checkbox>
          </a-form-item>
          <a-form-item
            v-if="mfaRequired"
            label="动态验证码或恢复码"
            name="mfaCode"
            :rules="[{ required: true, message: '请输入动态验证码或恢复码' }]"
          >
            <a-input
              v-model:value="formState.mfaCode"
              size="large"
              autocomplete="one-time-code"
              autofocus
            />
          </a-form-item>
          <a-button
            block
            size="large"
            type="primary"
            html-type="submit"
            :loading="loading"
          >
            {{ mfaRequired ? "验证并进入" : "进入系统" }}
          </a-button>
          <a-button
            v-if="mfaRequired"
            block
            type="link"
            @click="resetMfaChallenge"
          >
            返回账号登录
          </a-button>
        </a-form>

        <p class="login-foot">
          使用企业账号登录。忘记密码或账号被锁定，请联系系统管理员。
        </p>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const auth = useAuthStore();
const route = useRoute();
const router = useRouter();
const loading = ref(false);
const errorMessage = ref("");
const mfaRequired = ref(false);
const rememberMe = ref(false);

const REMEMBER_KEY = "ops_erp_remember_credentials";

function encodeRemembered(value: string) {
  return btoa(encodeURIComponent(value));
}

function decodeRemembered(value: string) {
  return decodeURIComponent(atob(value));
}

function loadRememberedCredentials() {
  try {
    const raw = localStorage.getItem(REMEMBER_KEY);
    if (!raw) return;
    const saved = JSON.parse(raw) as { username?: string };
    if (saved.username) formState.username = decodeRemembered(saved.username);
    rememberMe.value = Boolean(saved.username);
  } catch {
    localStorage.removeItem(REMEMBER_KEY);
  }
}

function saveRememberedCredentials() {
  if (rememberMe.value) {
    localStorage.setItem(
      REMEMBER_KEY,
      JSON.stringify({
        username: encodeRemembered(formState.username.trim()),
      }),
    );
  } else {
    localStorage.removeItem(REMEMBER_KEY);
  }
}

const formState = reactive({
  username: "",
  password: "",
  mfaCode: "",
});

// 仅允许站内相对路径（单斜杠开头且不含协议/双斜杠），并经路由解析命中内部路由，
// 否则回退到 /dashboard，避免开放重定向（如 /login?redirect=//evil.com）。
function isSafeInternalRedirect(target: string): boolean {
  if (
    !target.startsWith("/") ||
    target.startsWith("//") ||
    target.includes("\\")
  ) {
    return false;
  }
  const resolved = router.resolve(target);
  return (
    resolved.matched.length > 0 &&
    resolved.matched.every(
      (record) => record.name !== undefined || record.path !== undefined,
    )
  );
}

async function handleLogin() {
  loading.value = true;
  errorMessage.value = "";
  try {
    const authenticated = await auth.login(
      formState.username,
      formState.password,
      formState.mfaCode || undefined,
    );
    if (!authenticated) {
      mfaRequired.value = true;
      errorMessage.value = "请输入验证器中的动态验证码，或使用一个恢复码";
      return;
    }
    saveRememberedCredentials();
    const requested =
      typeof route.query.redirect === "string"
        ? route.query.redirect
        : "/dashboard";
    const redirect = isSafeInternalRedirect(requested)
      ? requested
      : "/dashboard";
    await router.replace(redirect);
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : "登录失败";
  } finally {
    loading.value = false;
  }
}

function resetMfaChallenge() {
  mfaRequired.value = false;
  formState.mfaCode = "";
  errorMessage.value = "";
}

onMounted(loadRememberedCredentials);
</script>
