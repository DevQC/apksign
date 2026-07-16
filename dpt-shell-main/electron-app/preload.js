const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("apkProtector", {
  isElectron: true,
  openPath: (options) => ipcRenderer.invoke("dialog:openPath", options),
  defaultPaths: () => ipcRenderer.invoke("app:defaultPaths"),
  openOutput: (targetPath) => ipcRenderer.invoke("shell:openPath", targetPath),
  checkEnvironment: (payload) => ipcRenderer.invoke("protector:doctor", payload),
  runProtect: (request) => ipcRenderer.invoke("protector:protect", request),
  onLog: (callback) => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on("protector-log", listener);
    return () => ipcRenderer.removeListener("protector-log", listener);
  }
});
