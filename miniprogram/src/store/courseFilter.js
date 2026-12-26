// 课程 Tab 页筛选中转（Tab 页无法通过 URL query 传参，首页搜索/工种导航先写入这里再 switchTab）
import { ref } from 'vue'

// { workTypeId, keyword, name }，课程列表页 onShow 读取后立即清空
export const courseFilter = ref(null)
