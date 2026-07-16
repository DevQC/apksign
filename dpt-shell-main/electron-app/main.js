const { app, BrowserWindow, dialog, ipcMain, shell } = require("electron");
const path = require("path");
const fs = require("fs");
const { spawn } = require("child_process");

let mainWindow;

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 1040,
    minHeight: 720,
    title: "APK Protector",
    backgroundColor: "#f4f2ee",
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });

  mainWindow.loadFile(path.join(resourceRoot(), "web-ui", "index.html"));
}

app.whenReady().then(createWindow);

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});

app.on("activate", () => {
  if (BrowserWindow.getAllWindows().length === 0) createWindow();
});

ipcMain.handle("dialog:openPath", async (_event, options = {}) => {
  const result = await dialog.showOpenDialog(mainWindow, {
    properties: options.directory ? ["openDirectory"] : ["openFile"],
    filters: options.filters || []
  });
  if (result.canceled || result.filePaths.length === 0) return null;
  return result.filePaths[0];
});

ipcMain.handle("app:defaultPaths", async () => {
  const root = resourceRoot();
  return {
    root,
    outputDir: path.join(root, "output"),
    dptJar: path.join(root, "executable", "dpt.jar"),
    androidSdk: process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT || ""
  };
});

ipcMain.handle("shell:openPath", async (_event, targetPath) => {
  if (!targetPath) return;
  await shell.openPath(targetPath);
});

ipcMain.handle("protector:doctor", async (event, payload = {}) => {
  const jar = findCliJar();
  const args = ["-jar", jar, "doctor"];
  if (payload.androidSdk) {
    args.push("--android-sdk", payload.androidSdk);
  }
  return runJava(event.sender, args);
});

ipcMain.handle("protector:protect", async (event, request) => {
  validateRequest(request);
  const jar = findCliJar();
  const args = [
    "-jar", jar,
    "protect",
    "--input", request.inputApk,
    "--output", request.outputDir,
    "--dpt-jar", request.dptJar,
    "--ks", request.keystore,
    "--ks-alias", request.alias,
    "--ks-pass-env", "APK_PROTECTOR_KS_PASS",
    "--key-pass-env", "APK_PROTECTOR_KEY_PASS",
    "--v1", String(Boolean(request.v1)),
    "--v2", String(Boolean(request.v2)),
    "--v3", String(Boolean(request.v3)),
    "--v4", String(Boolean(request.v4))
  ];

  if (request.androidSdk) args.push("--android-sdk", request.androidSdk);
  if (request.buildTools) args.push("--build-tools", request.buildTools);
  if (request.force) args.push("--force");
  if (request.dryRun) args.push("--dry-run");

  return runJava(event.sender, args, {
    APK_PROTECTOR_KS_PASS: request.keystorePassword,
    APK_PROTECTOR_KEY_PASS: request.keyPassword || request.keystorePassword
  });
});

function runJava(webContents, args, extraEnv = {}) {
  return new Promise((resolve, reject) => {
    const commandText = `java ${sanitizeArgs(args).join(" ")}`;
    webContents.send("protector-log", { stream: "system", line: commandText });

    const child = spawn(javaCommand(), args, {
      env: { ...process.env, ...extraEnv },
      stdio: ["ignore", "pipe", "pipe"]
    });

    let stdout = "";
    let stderr = "";

    child.stdout.on("data", (chunk) => {
      const text = chunk.toString();
      stdout += text;
      emitLines(webContents, "stdout", text);
    });

    child.stderr.on("data", (chunk) => {
      const text = chunk.toString();
      stderr += text;
      emitLines(webContents, "stderr", text);
    });

    child.on("error", (error) => reject(error.message));
    child.on("close", (code) => {
      resolve({ exitCode: code ?? -1, stdout, stderr });
    });
  });
}

function emitLines(webContents, stream, text) {
  text.split(/\r?\n/).filter(Boolean).forEach((line) => {
    webContents.send("protector-log", { stream, line });
  });
}

function findCliJar() {
  const candidates = [
    path.resolve(__dirname, "../protector-cli/build/libs/protector-cli-all.jar"),
    path.resolve(process.cwd(), "../protector-cli/build/libs/protector-cli-all.jar"),
    path.resolve(process.cwd(), "protector-cli/build/libs/protector-cli-all.jar"),
    path.join(process.resourcesPath || "", "protector-cli-all.jar")
  ];
  const found = candidates.find((candidate) => candidate && fs.existsSync(candidate));
  if (!found) {
    throw new Error("protector-cli-all.jar not found. Run `sh ./gradlew :protector-cli:shadowJar` first.");
  }
  return found;
}

function resourceRoot() {
  return app.isPackaged ? process.resourcesPath : path.resolve(__dirname, "..");
}

function javaCommand() {
  if (process.env.JAVA_HOME) {
    const javaPath = path.join(process.env.JAVA_HOME, "bin", process.platform === "win32" ? "java.exe" : "java");
    if (fs.existsSync(javaPath)) return javaPath;
  }
  return "java";
}

function sanitizeArgs(args) {
  return args.map((arg) => /PASS|pass:/i.test(arg) ? "******" : arg);
}

function validateRequest(request) {
  const required = [
    ["APK", request.inputApk],
    ["output", request.outputDir],
    ["DPT JAR", request.dptJar],
    ["keystore", request.keystore],
    ["alias", request.alias],
    ["keystore password", request.keystorePassword]
  ];
  const missing = required.find(([, value]) => !value || !String(value).trim());
  if (missing) throw new Error(`${missing[0]} is required`);
}
