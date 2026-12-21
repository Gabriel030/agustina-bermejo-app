import { PASSWORD } from '../fixtures/accounts.js';

export class PasskeyProfilePage {
  constructor(page) {
    this.page = page;
    this.section = page.getByRole('heading', { name: 'Ingreso con huella' });
    this.devices = page.getByRole('list', { name: 'Dispositivos con ingreso con huella' });
    this.dialog = page.getByRole('dialog');
  }

  async open() {
    await this.page.goto('/perfil');
    await this.page.getByRole('tab', { name: 'Seguridad' }).click();
  }

  async activate(deviceName) {
    await this.page.getByRole('button', { name: 'Activar ingreso con huella' }).click();
    await this.dialog.getByLabel('Contraseña actual').fill(PASSWORD);
    await this.dialog.getByRole('button', { name: 'Continuar' }).click();
    await this.dialog.getByLabel('Nombre', { exact: true }).fill(deviceName);
    await this.dialog.getByRole('button', { name: 'Guardar' }).click();
  }

  async remove(deviceName) {
    await this.page.getByRole('button', { name: `Quitar ${deviceName}` }).click();
    await this.page.getByRole('button', { name: 'Quitar dispositivo' }).click();
  }
}
