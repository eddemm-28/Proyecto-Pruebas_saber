package co.edu.unicauca.saberpro.users.domain;

import co.edu.unicauca.saberpro.users.domain.model.PasswordPolicy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    @Test
    void contrasenaSeguraNoTieneErrores() {
        assertThat(PasswordPolicy.validate("Segura12*")).isEmpty();
    }

    @Test
    void cortaSinMayusculaNiEspecialDaTresErrores() {
        assertThat(PasswordPolicy.validate("abc12")).hasSize(3);
    }

    @Test
    void vaciaDaUnSoloError() {
        assertThat(PasswordPolicy.validate("")).hasSize(1);
        assertThat(PasswordPolicy.validate(null)).hasSize(1);
    }

    @Test
    void sinDigitoSeRechaza() {
        assertThat(PasswordPolicy.validate("Segura**")).anyMatch(e -> e.contains("dígito"));
    }
}
