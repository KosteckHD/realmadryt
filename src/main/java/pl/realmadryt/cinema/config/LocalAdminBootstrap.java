package pl.realmadryt.cinema.config;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.realmadryt.cinema.user.*;
import pl.realmadryt.cinema.user.Role;
@Configuration @Profile("local")
public class LocalAdminBootstrap {
 @Bean ApplicationRunner createLocalAdmin(UserRepository users,PasswordEncoder encoder,Environment env){return args->{
  String email=env.getProperty("ADMIN_EMAIL"),password=env.getProperty("ADMIN_PASSWORD");
  if(email==null || email.isBlank() || password==null || password.length()<12 || password.getBytes(StandardCharsets.UTF_8).length>72)throw new IllegalStateException("Ustaw poprawne ADMIN_EMAIL oraz ADMIN_PASSWORD (12 znaków do 72 bajtów UTF-8).");
  email=email.trim().toLowerCase(Locale.ROOT);
  if(!users.existsByEmail(email))users.save(new User("Administrator","Lokalny",email,encoder.encode(password),Role.ADMIN));
 };}
}
