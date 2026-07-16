const apkInput = document.querySelector("#apkInput");
const apkDrop = document.querySelector("#apkDrop");
const apkName = document.querySelector("#apkName");
const apkMeta = document.querySelector("#apkMeta");
const ksInput = document.querySelector("#ksInput");
const ksName = document.querySelector("#ksName");
const inputState = document.querySelector("#inputState");
const outputDir = document.querySelector("#outputDir");
const dptJar = document.querySelector("#dptJar");
const sdkPath = document.querySelector("#sdkPath");
const alias = document.querySelector("#alias");
const buildTools = document.querySelector("#buildTools");
const signingPreset = document.querySelector("#signingPreset");
const presetName = document.querySelector("#presetName");
const savePreset = document.querySelector("#savePreset");
const deletePreset = document.querySelector("#deletePreset");
const saveSecret = document.querySelector("#saveSecret");
const startBtn = document.querySelector("#startBtn");
const doctorBtn = document.querySelector("#doctorBtn");
const clearLog = document.querySelector("#clearLog");
const copyReport = document.querySelector("#copyReport");
const pickOutputDir = document.querySelector("#pickOutputDir");
const pickDptJar = document.querySelector("#pickDptJar");
const pickSdkPath = document.querySelector("#pickSdkPath");
const logs = document.querySelector("#logs");
const progressBar = document.querySelector("#progressBar");
const currentStage = document.querySelector("#currentStage");
const percent = document.querySelector("#percent");
const reportState = document.querySelector("#reportState");
const targetName = document.querySelector("#targetName");
const packageName = document.querySelector("#packageName");
const dexCount = document.querySelector("#dexCount");
const abiList = document.querySelector("#abiList");
const stages = Array.from(document.querySelectorAll("#stages li"));

let selectedApk = null;
let selectedKs = null;
let selectedApkPath = "";
let selectedKsPath = "";
let running = false;
const desktopApi = window.apkProtector;
const isDesktop = Boolean(desktopApi);
const signingPresetKey = "apkProtector.signingPresets.v1";
let signingPresets = loadSigningPresets();

const pipeline = [
  ["校验", "检查 APK 文件、ZIP 结构和输出路径"],
  ["信息", "读取包名、DEX 数量和 ABI"],
  ["DPT", "调用 DPT Shell 外部进程"],
  ["对齐", "执行 zipalign 并校验"],
  ["签名", "使用 apksigner 重新签名"],
  ["验证", "验证签名和输出完整性"]
];

if (isDesktop) {
  desktopApi.onLog((event) => {
    appendLog(event.stream, event.line);
  });
  desktopApi.defaultPaths().then((defaults) => {
    outputDir.value = outputDir.value || defaults.outputDir || "";
    dptJar.value = dptJar.value || defaults.dptJar || "";
    sdkPath.value = sdkPath.value || defaults.androidSdk || "";
    appendLog("desktop", "Electron 桌面桥已连接");
  }).catch((error) => appendLog("error", String(error)));
}

renderSigningPresets();

apkDrop.addEventListener("click", async (event) => {
  if (!isDesktop) return;
  event.preventDefault();
  const path = await openPath({ filters: [{ name: "APK", extensions: ["apk"] }] });
  if (path) setApkPath(path);
});

apkInput.addEventListener("change", () => setApk(apkInput.files[0]));
ksInput.addEventListener("change", () => setKeystore(ksInput.files[0]));
ksInput.parentElement.addEventListener("click", async (event) => {
  if (!isDesktop) return;
  event.preventDefault();
  const path = await openPath({ filters: [{ name: "Keystore", extensions: ["jks", "keystore", "p12", "pfx"] }] });
  if (path) setKeystorePath(path);
});

signingPreset.addEventListener("change", () => {
  const preset = signingPresets.find((item) => item.id === signingPreset.value);
  if (!preset) {
    presetName.value = "";
    deletePreset.disabled = true;
    return;
  }
  applySigningPreset(preset);
});

savePreset.addEventListener("click", () => {
  const selected = signingPresets.find((item) => item.id === signingPreset.value);
  const name = presetName.value.trim() || selected?.name || "";
  if (!name) {
    appendLog("signing", "请输入签名配置名称");
    return;
  }
  if (!selectedKsPath) {
    appendLog("signing", "请先选择签名文件后再保存配置");
    return;
  }
  if (!alias.value.trim()) {
    appendLog("signing", "请先填写 Key Alias");
    return;
  }

  const existing = signingPresets.find((item) => item.id === signingPreset.value || item.name === name);
  const preset = createSigningPreset(existing?.id || createId(), name);
  signingPresets = [
    preset,
    ...signingPresets.filter((item) => item.id !== preset.id && item.name !== preset.name)
  ];
  persistSigningPresets();
  renderSigningPresets(preset.id);
  appendLog("signing", `签名配置已保存: ${preset.name}`);
});

deletePreset.addEventListener("click", () => {
  const id = signingPreset.value;
  const preset = signingPresets.find((item) => item.id === id);
  if (!preset) return;
  signingPresets = signingPresets.filter((item) => item.id !== id);
  persistSigningPresets();
  renderSigningPresets();
  appendLog("signing", `签名配置已删除: ${preset.name}`);
});

["dragenter", "dragover"].forEach((eventName) => {
  apkDrop.addEventListener(eventName, (event) => {
    event.preventDefault();
    apkDrop.classList.add("dragging");
  });
});

["dragleave", "drop"].forEach((eventName) => {
  apkDrop.addEventListener(eventName, (event) => {
    event.preventDefault();
    apkDrop.classList.remove("dragging");
  });
});

apkDrop.addEventListener("drop", (event) => {
  const file = event.dataTransfer.files[0];
  if (file) setApk(file);
});

doctorBtn.addEventListener("click", () => {
  if (!isDesktop) {
    appendLog("doctor", `Java 17+ / Android SDK / Build Tools / DPT JAR 待由后端 CLI 检查`);
    appendLog("doctor", `SDK: ${sdkPath.value || "$ANDROID_HOME"}`);
    appendLog("doctor", `DPT: ${dptJar.value || "./executable/dpt.jar"}`);
    return;
  }
  runDoctor();
});

clearLog.addEventListener("click", () => {
  logs.textContent = "[ready] 日志已清空";
});

copyReport.addEventListener("click", async () => {
  const summary = [
    `APK: ${targetName.textContent}`,
    `Package: ${packageName.textContent}`,
    `DEX: ${dexCount.textContent}`,
    `ABI: ${abiList.textContent}`,
    `Output: ${outputDir.value || "./output"}`
  ].join("\n");
  await navigator.clipboard.writeText(summary);
  appendLog("report", "报告摘要已复制");
});

startBtn.addEventListener("click", async () => {
  if (running) return;
  if (!selectedApk && !selectedApkPath) {
    appendLog("error", "请先选择 APK 文件");
    inputState.textContent = "缺少 APK";
    return;
  }
  if (isDesktop && !selectedApkPath) {
    appendLog("error", "Electron 未获取到 APK 的本地路径，请点击 APK 区域使用系统文件选择器重新选择");
    inputState.textContent = "缺少本地路径";
    return;
  }
  if (!selectedKs && !selectedKsPath) {
    appendLog("error", "请先选择签名文件");
    return;
  }
  if (isDesktop && !selectedKsPath) {
    appendLog("error", "Electron 未获取到签名文件的本地路径，请点击签名文件区域使用系统文件选择器重新选择");
    return;
  }
  if (isDesktop) {
    runProtect();
    return;
  }

  running = true;
  startBtn.textContent = "处理中";
  reportState.textContent = "生成中";
  resetStages();

  for (let index = 0; index < pipeline.length; index += 1) {
    const [stage, message] = pipeline[index];
    setStage(index, stage);
    appendLog(stage, message);
    await delay(520);
  }

  const stem = selectedApk.name.replace(/\.apk$/i, "");
  targetName.textContent = `${stem}-protected-signed.apk`;
  packageName.textContent = guessPackageName(stem);
  dexCount.textContent = selectedApk.size > 12_000_000 ? "MultiDex 可能" : "1+";
  abiList.textContent = "自动检测";
  reportState.textContent = "已就绪";
  appendLog("done", "前端流程预览完成，可接入 protector-cli protect");
  running = false;
  startBtn.textContent = "开始加固";
});

pickOutputDir.addEventListener("click", async () => {
  if (!isDesktop) return;
  const path = await openPath({ directory: true });
  if (path) outputDir.value = path;
});

pickDptJar.addEventListener("click", async () => {
  if (!isDesktop) return;
  const path = await openPath({ filters: [{ name: "JAR", extensions: ["jar"] }] });
  if (path) dptJar.value = path;
});

pickSdkPath.addEventListener("click", async () => {
  if (!isDesktop) return;
  const path = await openPath({ directory: true });
  if (path) sdkPath.value = path;
});

function setApk(file) {
  selectedApk = file;
  selectedApkPath = file.path || "";
  apkName.textContent = file.name;
  apkMeta.textContent = `${formatBytes(file.size)} · ${file.type || "application/vnd.android.package-archive"}`;
  inputState.textContent = selectedApkPath || !isDesktop
    ? (file.name.toLowerCase().endsWith(".apk") ? "已选择" : "扩展名异常")
    : "缺少本地路径";
  targetName.textContent = file.name.replace(/\.apk$/i, "-protected-signed.apk");
  appendLog("input", selectedApkPath ? `已选择 APK: ${selectedApkPath}` : `已选择 APK: ${file.name}，但未获取到本地路径`);
}

function setApkPath(path) {
  selectedApk = null;
  selectedApkPath = path;
  const name = basename(path);
  apkName.textContent = name;
  apkMeta.textContent = "本地路径已选择";
  inputState.textContent = name.toLowerCase().endsWith(".apk") ? "已选择" : "扩展名异常";
  targetName.textContent = name.replace(/\.apk$/i, "-protected-signed.apk");
  appendLog("input", `已选择 APK: ${path}`);
}

function setKeystore(file) {
  selectedKs = file;
  selectedKsPath = file.path || "";
  ksName.textContent = selectedKsPath ? `${file.name} · ${formatBytes(file.size)}` : `${file.name} · 缺少本地路径`;
  appendLog("signing", selectedKsPath ? `已选择签名文件: ${selectedKsPath}` : `已选择签名文件: ${file.name}，但未获取到本地路径`);
}

function setKeystorePath(path) {
  selectedKs = null;
  selectedKsPath = path;
  ksName.textContent = basename(path);
  appendLog("signing", `已选择签名文件: ${path}`);
}

function createSigningPreset(id, name) {
  const checks = getSigningChecks();
  return {
    id,
    name,
    keystore: selectedKsPath,
    alias: alias.value.trim(),
    buildTools: buildTools.value.trim(),
    keystorePassword: saveSecret.checked ? document.querySelector("#ksPass").value : "",
    keyPassword: saveSecret.checked ? document.querySelector("#keyPass").value : "",
    saveSecret: saveSecret.checked,
    v1: checks[0],
    v2: checks[1],
    v3: checks[2],
    v4: checks[3],
    updatedAt: Date.now()
  };
}

function applySigningPreset(preset) {
  presetName.value = preset.name;
  alias.value = preset.alias || "";
  buildTools.value = preset.buildTools || "";
  saveSecret.checked = Boolean(preset.saveSecret);
  document.querySelector("#ksPass").value = preset.keystorePassword || "";
  document.querySelector("#keyPass").value = preset.keyPassword || "";
  if (preset.keystore) setKeystorePath(preset.keystore);
  setSigningChecks([
    preset.v1 !== false,
    preset.v2 !== false,
    preset.v3 !== false,
    preset.v4 === true
  ]);
  deletePreset.disabled = false;
  appendLog("signing", `已加载签名配置: ${preset.name}`);
}

function renderSigningPresets(selectedId = "") {
  signingPreset.innerHTML = `<option value="">未选择配置</option>`;
  signingPresets
    .slice()
    .sort((a, b) => b.updatedAt - a.updatedAt)
    .forEach((preset) => {
      const option = document.createElement("option");
      option.value = preset.id;
      option.textContent = preset.name;
      signingPreset.appendChild(option);
    });
  signingPreset.value = selectedId;
  deletePreset.disabled = !selectedId;
}

function loadSigningPresets() {
  try {
    const parsed = JSON.parse(localStorage.getItem(signingPresetKey) || "[]");
    return Array.isArray(parsed) ? parsed.filter((item) => item && item.id && item.name) : [];
  } catch {
    return [];
  }
}

function persistSigningPresets() {
  localStorage.setItem(signingPresetKey, JSON.stringify(signingPresets));
}

function createId() {
  return crypto.randomUUID ? crypto.randomUUID() : `preset-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function getSigningChecks() {
  return Array.from(document.querySelectorAll(".switches input")).map((input) => input.checked);
}

function setSigningChecks(values) {
  document.querySelectorAll(".switches input").forEach((input, index) => {
    input.checked = values[index] !== false;
  });
}

async function runDoctor() {
  appendLog("doctor", "开始检查本机环境");
  try {
    const result = await desktopApi.checkEnvironment({
      androidSdk: sdkPath.value || null
    });
    appendLog("doctor", `退出码: ${result.exitCode}`);
    if (result.exitCode !== 0) appendLog("doctor", result.stderr || result.stdout);
  } catch (error) {
    appendLog("error", String(error));
  }
}

async function runProtect() {
  running = true;
  startBtn.textContent = "处理中";
  reportState.textContent = "生成中";
  resetStages();
  setStage(0, "校验");

  const checks = getSigningChecks();
  const request = {
    inputApk: selectedApkPath,
    outputDir: outputDir.value || "./output",
    dptJar: dptJar.value || "./executable/dpt.jar",
    androidSdk: sdkPath.value || null,
    buildTools: buildTools.value || null,
    keystore: selectedKsPath,
    alias: alias.value,
    keystorePassword: document.querySelector("#ksPass").value,
    keyPassword: document.querySelector("#keyPass").value || null,
    v1: checks[0],
    v2: checks[1],
    v3: checks[2],
    v4: checks[3],
    force: true,
    dryRun: false
  };

  try {
    appendLog("start", "调用 protector-cli protect");
    appendLog("input", `APK 路径: ${request.inputApk}`);
    appendLog("input", `输出目录: ${request.outputDir}`);
    appendLog("input", `DPT JAR: ${request.dptJar}`);
    const result = await desktopApi.runProtect(request);
    const apkFileName = basename(request.inputApk).replace(/\.apk$/i, "-protected-signed.apk");
    targetName.textContent = apkFileName;
    packageName.textContent = "见 JSON 报告";
    dexCount.textContent = "见 JSON 报告";
    abiList.textContent = "见 JSON 报告";
    reportState.textContent = result.exitCode === 0 ? "已生成" : "失败";
    setStage(result.exitCode === 0 ? pipeline.length - 1 : 0, result.exitCode === 0 ? "完成" : "失败");
    appendLog("done", `退出码: ${result.exitCode}`);
    if (result.exitCode !== 0 && (result.stderr || result.stdout)) {
      appendLog("error", result.stderr || result.stdout);
    }
  } catch (error) {
    reportState.textContent = "失败";
    appendLog("error", String(error));
  } finally {
    running = false;
    startBtn.textContent = "开始加固";
  }
}

function setStage(index, title) {
  const value = Math.round(((index + 1) / pipeline.length) * 100);
  progressBar.style.width = `${value}%`;
  percent.textContent = `${value}%`;
  currentStage.textContent = title;
  stages.forEach((item, itemIndex) => {
    item.classList.toggle("done", itemIndex < index);
    item.classList.toggle("active", itemIndex === index);
  });
}

function resetStages() {
  progressBar.style.width = "0";
  percent.textContent = "0%";
  stages.forEach((item) => item.classList.remove("done", "active"));
}

function appendLog(scope, message) {
  const line = `[${new Date().toLocaleTimeString()}] [${scope}] ${message}`;
  logs.textContent = `${logs.textContent}\n${line}`;
  logs.scrollTop = logs.scrollHeight;
}

function formatBytes(bytes) {
  if (!bytes) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const power = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  return `${(bytes / 1024 ** power).toFixed(power ? 1 : 0)} ${units[power]}`;
}

function guessPackageName(stem) {
  const clean = stem.toLowerCase().replace(/[^a-z0-9]+/g, ".").replace(/^\.+|\.+$/g, "");
  return clean ? `com.example.${clean.split(".")[0]}` : "-";
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function openPath(options) {
  if (!isDesktop) return null;
  return desktopApi.openPath(options);
}

function basename(path) {
  return String(path).split(/[\\/]/).filter(Boolean).pop() || String(path);
}
