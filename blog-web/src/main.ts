import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import './styles/variables.css'
import './styles/main.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)
// Element Plus 改为按需引入（见 vite.config.ts），中文 locale 在 App.vue 的 ElConfigProvider 注入

app.mount('#app')
