import { createApp } from "vue";
import { createPinia } from "pinia";
import "ant-design-vue/dist/reset.css";
import "./assets/main.css";
import App from "./App.vue";
import router from "./router";
import { initTheme } from "./theme";

initTheme();

const app = createApp(App);
app.use(createPinia()).use(router).mount("#app");
