package pl.realmadryt.cinema.security;
import java.util.Locale;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import pl.realmadryt.cinema.user.UserRepository;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return PasswordEncoderFactories.createDelegatingPasswordEncoder();}
 @Bean UserDetailsService userDetailsService(UserRepository users){return name->users.findByEmail(name.trim().toLowerCase(Locale.ROOT)).map(CinemaPrincipal::from).orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));}
 @Bean SecurityFilterChain filterChain(HttpSecurity http,UserRepository users) throws Exception {
  http.authorizeHttpRequests(auth -> auth
   .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
   .requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/v3/api-docs", "/v3/api-docs/**",
     "/swagger-ui.html", "/swagger-ui/**").permitAll()
   .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
   .requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/*", "/api/categories", "/api/categories/*").permitAll()
   .requestMatchers("/api/movies/**", "/api/categories/**").hasAnyRole("EMPLOYEE", "ADMIN")
   .requestMatchers("/api/users/me/selected-movies", "/api/users/me/selected-movies/*").hasRole("CUSTOMER")
   .requestMatchers("/api/users/me").authenticated()
   .requestMatchers("/api/users/**").hasRole("ADMIN")
   .anyRequest().authenticated())
   .formLogin(form->form.loginProcessingUrl("/api/auth/login").usernameParameter("email").passwordParameter("password").successHandler((req,res,auth)->res.setStatus(204)).failureHandler((req,res,e)->{res.setStatus(401);res.setContentType("application/problem+json");res.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\"}");}).permitAll())
   .logout(logout->logout.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,auth)->res.setStatus(204)))
   .exceptionHandling(errors->errors.authenticationEntryPoint((req,res,e)->{res.setStatus(401);res.setContentType("application/problem+json");res.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\"}");}).accessDeniedHandler((req,res,e)->{res.setStatus(403);res.setContentType("application/problem+json");res.getWriter().write("{\"status\":403,\"title\":\"Forbidden\"}");}))
   .addFilterAfter(new ActiveUserFilter(users),UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
}
