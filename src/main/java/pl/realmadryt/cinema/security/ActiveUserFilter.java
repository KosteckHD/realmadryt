package pl.realmadryt.cinema.security;
import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import pl.realmadryt.cinema.user.UserRepository;
public class ActiveUserFilter extends OncePerRequestFilter {
 private final UserRepository users;
 public ActiveUserFilter(UserRepository users){this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException {
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth!=null && auth.getPrincipal() instanceof CinemaPrincipal p && !users.existsById(p.id())){
   SecurityContextHolder.clearContext();var session=request.getSession(false);if(session!=null)session.invalidate();response.setStatus(401);response.setContentType("application/problem+json");response.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\"}");return;
  }
  chain.doFilter(request,response);
 }
}
