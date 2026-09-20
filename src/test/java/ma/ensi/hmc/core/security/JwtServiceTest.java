package ma.ensi.hmc.core.security;

import ma.ensi.hmc.modules.users.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtServiceTest {

    private static final String SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private User user;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("user@hmc.ma");
        when(user.getFirstName()).thenReturn("Ali");
        when(user.getLastName()).thenReturn("Test");
        when(user.getPassword()).thenReturn("hash");

        userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("user@hmc.ma");
    }

    @Test
    void token_contient_le_bon_email() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generateToken(user);
        assertThat(service.extractUsername(token)).isEqualTo("user@hmc.ma");
    }

    @Test
    void token_valide_est_accepte() {
        JwtService service = new JwtService(SECRET, 60_000);
        assertThat(service.isTokenValid(service.generateToken(user), userDetails)).isTrue();
    }

    @Test
    void token_expire_est_refuse() {
        JwtService service = new JwtService(SECRET, -1_000);
        assertThat(service.isTokenValid(service.generateToken(user), userDetails)).isFalse();
    }

    @Test
    void token_bidon_est_refuse() {
        JwtService service = new JwtService(SECRET, 60_000);
        assertThat(service.isTokenValid("abc.def.ghi", userDetails)).isFalse();
    }
}