const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('coreApi', {
  theme: ipcRenderer.sendSync('get-theme'),
  mods: {
    search: (params) => ipcRenderer.invoke('mods-search', params),
    install: (id) => ipcRenderer.invoke('mods-install', id),
    list: () => ipcRenderer.invoke('mods-list'),
    toggle: (file, on) => ipcRenderer.invoke('mods-toggle', file, on),
    remove: (file) => ipcRenderer.invoke('mods-remove', file),
    update: () => ipcRenderer.invoke('mods-update'),
    openFolder: () => ipcRenderer.invoke('open-mods-folder'),
  },
  init: () => ipcRenderer.invoke('init'),
  login: () => ipcRenderer.invoke('login'),
  logout: () => ipcRenderer.invoke('logout'),
  launch: () => ipcRenderer.invoke('launch'),
  saveSettings: (s) => ipcRenderer.invoke('save-settings', s),
  openFolder: () => ipcRenderer.invoke('open-folder'),
  installUpdate: () => ipcRenderer.invoke('install-update'),
  checkUpdate: () => ipcRenderer.invoke('check-update'),
  refreshPalette: () => ipcRenderer.invoke('refresh-palette'),
  skin: () => ipcRenderer.invoke('skin'),
  cape: {
    get: () => ipcRenderer.invoke('cape-get'),
    pick: () => ipcRenderer.invoke('cape-pick'),
    remove: () => ipcRenderer.invoke('cape-remove'),
  },
  window: (action) => ipcRenderer.send('window', action),
  on: (channel, fn) => {
    if (['log', 'progress', 'state', 'update', 'palette', 'account', 'account-error', 'skin-changed', 'cape-changed'].includes(channel)) {
      ipcRenderer.on(channel, (_e, payload) => fn(payload));
    }
  },
});
