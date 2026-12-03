package com.example.usuarios.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.UUID;

import com.example.usuarios.dto.GoogleTokenInfoDTO;
import com.example.usuarios.client.GoogleClient;
import com.example.usuarios.dto.CambiarClaveDTO;
import com.example.usuarios.dto.GoogleLoginDTO;
import com.example.usuarios.dto.LoginDTO;
import com.example.usuarios.dto.LoginRespuestaDTO;
import com.example.usuarios.dto.RegistroDTO;
import com.example.usuarios.dto.UsuarioDTO;
import com.example.usuarios.exception.CredencialesInvalidasException;
import com.example.usuarios.exception.UsuarioNoEncontradoException;
import com.example.usuarios.mapper.UsuarioMapper;
import com.example.usuarios.model.Usuario;
import com.example.usuarios.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepo;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;
    private final GoogleClient googleClient;
    private final JwtService jwtService;

    public UsuarioService(UsuarioRepository usuarioRepo, UsuarioMapper usuarioMapper,
                          PasswordEncoder passwordEncoder, GoogleClient googleClient, JwtService jwtService){
        this.usuarioRepo = usuarioRepo;
        this.usuarioMapper = usuarioMapper;
        this.passwordEncoder = passwordEncoder;
        this.googleClient = googleClient;
        this.jwtService = jwtService;
    }

    //obtiene todos los usuarios
    public List<Usuario> obtenerUsuarios(){
        return usuarioRepo.findAll();
    }

    //obtiene un usuario por id o error 404 si no existe
    public Usuario obtenerUsuarioById(Long id){
        return usuarioRepo.findById(id)
            .orElseThrow(UsuarioNoEncontradoException::new);
    }

    //obtiene un usuario por correo o error 404 si no existe
    public Usuario obtenerUsuarioByCorreo(String correo){
        return usuarioRepo.findByCorreo(correo)
            .orElseThrow(UsuarioNoEncontradoException::new);
    }

    //cuenta la cantidad de usuarios (metrica dashboard)
    public long contarUsuarios(){
        return usuarioRepo.count();
    }

    //buscar por el correo y deja pasar solo si la constraseña coincide con el hash
    public LoginRespuestaDTO login(LoginDTO dto){
        Usuario usuario = usuarioRepo.findByCorreo(dto.getCorreo())
            .filter(u -> passwordEncoder.matches(
                dto.getContrasena(),
                u.getContrasena()
            ))
            .orElseThrow(CredencialesInvalidasException::new);

        return crearRespuestaLogin(usuario);
    }

    //login con google: valida el token con Google (401 si es invalido)
    //y deja entrar solo si el correo ya tiene cuenta (404 si no la tiene)
    public LoginRespuestaDTO loginConGoogle(GoogleLoginDTO dto){
        GoogleTokenInfoDTO datos = googleClient.obtenerDatosVerificados(dto.getCredential());

        Usuario usuario = usuarioRepo.findByCorreo(datos.getEmail())
            .orElseGet(() -> crearUsuarioDeGoogle(datos));

        return crearRespuestaLogin(usuario);
    }

    //crea una cuenta "cliente" con los datos que entrega Google
    private Usuario crearUsuarioDeGoogle(GoogleTokenInfoDTO datos){
        Usuario nuevo = new Usuario();
        nuevo.setCorreo(datos.getEmail());
        nuevo.setNombre(datos.getNombre() != null ? datos.getNombre() : datos.getEmail());
        nuevo.setApellido(datos.getApellido() != null ? datos.getApellido() : "");
        // contraseña aleatoria: nadie puede entrar con ella por el login normal
        nuevo.setContrasena(passwordEncoder.encode(UUID.randomUUID().toString()));
        nuevo.setRol("cliente");
        return usuarioRepo.save(nuevo);
    }

    //genera el token y arma la respuesta de login (la usan el login normal y el de google)
    private LoginRespuestaDTO crearRespuestaLogin(Usuario usuario){
        String token = jwtService.generarToken(usuario);

        return new LoginRespuestaDTO(
            token,
            "Bearer",
            usuario.getId(),
            usuario.getCorreo(),
            usuario.getRol(),
            usuario.getNombre(),
            usuario.getApellido(),
            usuario.getTelefono(),
            usuario.getRegion(),
            usuario.getComuna()
        );
    }

     //valida el correo y las contraseñas, encripta la contraseña y guarda (el primer usuario creado tiene rol de admin)
    public Usuario registrar(RegistroDTO dto){
        if(usuarioRepo.existsByCorreo(dto.getCorreo())){
            throw new IllegalArgumentException("El correo ya esta registrado");
        }
        if(!dto.getContrasena().equals(dto.getContrasenaConf())){
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }

        Usuario usuario = usuarioMapper.toEntity(dto);
        usuario.setContrasena(passwordEncoder.encode(dto.getContrasena()));
        usuario.setRol(usuarioRepo.count() == 0 ? "admin" : "cliente");
        return usuarioRepo.save(usuario);
    }

    //verifica que el correo no sea de otro usuario y actualiza los datos (no la contraseña)
    public Usuario actualizar(Long id, UsuarioDTO dto){
        Usuario existing = obtenerUsuarioById(id);

        if(usuarioRepo.existsByCorreoAndIdNot(dto.getCorreo(), id)){
            throw new IllegalArgumentException("El correo ya esta registrado");
        }

        usuarioMapper.updateEntity(existing, dto);
        return usuarioRepo.save(existing);
    }

    //comprueba la contraseña actual y guarda la nueva encriptada
    public void cambiarClave(Long id, CambiarClaveDTO dto){
        Usuario existing = obtenerUsuarioById(id);

        if(!passwordEncoder.matches(dto.getContrasenaActual(), existing.getContrasena())){
            throw new IllegalArgumentException("La contraseña actual es incorrecta");
        }

        existing.setContrasena(passwordEncoder.encode(dto.getContrasenaNueva()));
        usuarioRepo.save(existing);
    }

    //eliminar un usuario por id
    public void eliminar(Long id){
        if(!usuarioRepo.existsById(id)){
            throw new UsuarioNoEncontradoException();
        }
        usuarioRepo.deleteById(id);
    }
}