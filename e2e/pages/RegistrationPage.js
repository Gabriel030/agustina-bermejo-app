export class RegistrationPage {
  constructor(page) {
    this.page = page;
    this.firstNameInput = page.getByPlaceholder('Nombre', { exact: true });
    this.lastNameInput = page.getByPlaceholder('Apellido', { exact: true });
    this.emailInput = page.getByPlaceholder('tu@email.com');
    this.passwordInput = page.getByPlaceholder('Contraseña', { exact: true });
    this.repeatPasswordInput = page.getByPlaceholder('Repetir contraseña');
    this.birthDateInput = page.getByLabel('Fecha de nacimiento');
    this.noticesCheckbox = page.getByRole('checkbox');
    this.submitButton = page.getByRole('button', { name: 'Crear cuenta' });
  }

  async open() {
    await this.page.goto('/registrarse');
  }

  async fillAdult({ firstName, lastName, email, password }) {
    await this.firstNameInput.fill(firstName);
    await this.lastNameInput.fill(lastName);
    await this.emailInput.fill(email);
    await this.passwordInput.fill(password);
    await this.repeatPasswordInput.fill(password);
    await this.birthDateInput.fill('1995-04-12');
    await this.noticesCheckbox.check();
  }
}
