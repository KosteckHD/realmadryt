package pl.realmadryt.cinema.security;
import java.util.Collection;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import pl.realmadryt.cinema.user.User;
public final class CinemaPrincipal implements UserDetails, CredentialsContainer {
 private final Long id; private final String username; private final String role; private String password;
 private CinemaPrincipal(Long id,String username,String password,String role){this.id=id;this.username=username;this.password=password;this.role=role;}
 public static CinemaPrincipal from(User u){return new CinemaPrincipal(u.getId(),u.getEmail(),u.getPasswordHash(),u.getRole().name());}
 public Long id(){return id;}
 @Override public String getUsername(){return username;} @Override public String getPassword(){return password;}
 @Override public void eraseCredentials(){password=null;}
 @Override public Collection<? extends GrantedAuthority> getAuthorities(){return java.util.List.of(new SimpleGrantedAuthority("ROLE_"+role));}
}
