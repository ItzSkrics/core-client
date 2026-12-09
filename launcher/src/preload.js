const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('coreApi', {
  init: () => ipcRenderer.invoke('init'),
  login: () => ipcRenderer.invoke('login'),
  logout: () => ipcRenderer.invoke('logout'),
  launch: () => ipcRenderer.invoke('launch'),
  saveSettings: (s) => ipcRenderer.invoke('save-settings', s),
  openFolder: () => ipcRenderer.invoke('open-folder'),
  installUpdate: () => ipcRenderer.invoke('install-update'),
  window: (action) => ipcRenderer.send('window', action),
  on: (channel, fn) => {
    if (['log', 'progress', 'state', 'update'].includes(channel)) {
      ipcRenderer.on(channel, (_e, payload) => fn(payload));
    }
  },
});
