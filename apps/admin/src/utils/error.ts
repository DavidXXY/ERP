/** 把 unknown 类型的异常转成可展示的中文提示。 */
export function errorText(error: unknown, fallback = "操作失败"): string {
  if (error instanceof Error && error.message) return error.message;
  if (typeof error === "string" && error.trim()) return error;
  return fallback;
}
