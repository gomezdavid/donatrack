package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterBeneficiario;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterDonante;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegistroGoogle;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.InvalidCredentialsException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.scopes.AccesoScope;
import ar.edu.utn.frba.ddsi.webclient.services.AccessService;
import ar.edu.utn.frba.ddsi.webclient.utils.JwtClaimsReader;
import ar.edu.utn.frba.ddsi.webclient.utils.MensajeError;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Controller
@RequiredArgsConstructor
public class AccessController {
    private static final Logger log = LoggerFactory.getLogger(AccessController.class);
    private final AccessService service;
    private final AccesoScope draft;
    private final JwtClaimsReader jwtClaimsReader;

    // login con google: aca solo hace falta el client id (va en el link a google). El secreto
    // lo tiene auth-service, que es el que canjea el codigo
    @Value("${google.client-id:}")
    private String googleClientId;
    // tiene que ser igual a la registrada en el proyecto de google cloud
    @Value("${google.redirect-uri}")
    private String googleRedirectUri;

    // si no aparece el boton de google, esto dice por que
    @PostConstruct
    void avisarSiFaltaGoogle() {
        if (googleClientId.isBlank())
            log.warn("Login con Google desactivado: falta GOOGLE_CLIENT_ID (en ~/.donatrack/google.env o como variable de entorno)");
    }

    @ModelAttribute("provincias")
    public List<String> provincias(){return service.PROVINCIAS;}
    @ModelAttribute("draftDon")
    RegisterDonante draftDon(){
        return draft.getDonData();
    }
    @ModelAttribute("draftBen")
    RegisterBeneficiario draftBen(){return draft.getBenData();}
    @ModelAttribute("googleHabilitado")
    boolean googleHabilitado(){return !googleClientId.isBlank();}
    @ModelAttribute("registroGoogle")
    RegistroGoogle registroGoogle(){return draft.getGoogle();}


    @GetMapping(value = "/acceso/register/donante", params = "clear")
    public String clearRegistroDon(){
        draft.clearRegistroDonante();
        return "redirect:/acceso/register/donante";
    }

    @GetMapping(value = "/acceso/register/beneficiario", params = "clear")
    public String clearRegistroBen(){
        draft.clearRegistroBeneficiario();
        return "redirect:/acceso/register/beneficiario";
    }

    // por POST (con el token csrf): con un GET cualquier pagina de afuera podia cerrarte la sesion con un <img>
    @PostMapping("/acceso/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/home";
    }

    @GetMapping("/login")
    public String fastLogin() {return "redirect:/acceso/login";}

    @GetMapping("/register")
    public String fastRegister() {return "redirect:/acceso/register/donante";}

    @GetMapping("/acceso/register")
    public String register() {
        return "redirect:/acceso/register/donante";
    }

    @GetMapping("/acceso/login")
    public String login() {return "acceso/login";}

    @GetMapping("/acceso/register/donante")
    public String accesoDonante(Model model) {
        try {
            model.addAttribute("tiposOrganizacion", service.getTiposOrganizacion());
            // el select de rubro del donante juridico salia vacio porque se cargaba en la pantalla de la entidad
            model.addAttribute("rubros", service.getRubros());
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Los servidores se encuentran caídos, intente mas tarde");
            model.addAttribute("tiposOrganizacion", List.of());
            model.addAttribute("rubros", List.of());
        }

        return "acceso/register-donante";
    }

    @GetMapping("/acceso/register/beneficiario")
    public String accesoBeneficiario(Model model) {
        try {
            model.addAttribute("tiposEntidad", service.getTiposEntidad());
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Los servidores se encuentran caídos, intente mas tarde");
            model.addAttribute("tiposEntidad", List.of());
        }

        return "acceso/register-beneficiario";
    }



    @PostMapping("/acceso/login")
    public String login(
            @ModelAttribute LoginRequest request,
            HttpSession session,
            RedirectAttributes redirect
    ) {
        try {
            AuthResponseDTO result = logUser(request.username(), request.password(), session);
            switch (result.rol()){
                case "DONANTE", "BENEFICIARIO":
                    return entrar(result, session);
                case "ADMINISTRADOR":
                    // la contraseña no se guarda en la sesion
                    UsuarioResponse user = new UsuarioResponse(result.id(), request.username(), null, result.rol(), result.permisos());
                    session.setAttribute("user",     user);
                    session.setAttribute("userId",   user.id());
                    session.setAttribute("userName", user.username());
                    return "redirect:/admin";
                default: throw new BadRequestException("se recibio un rol inesperado");
            }
        } catch (InvalidCredentialsException e) {
            return "redirect:/acceso/login?error=true";
        } catch (ServerDownException e) {
            redirect.addFlashAttribute("errorMessage", "Los servidores se encuentran caidos, reintente mas tarde");
            return "redirect:/acceso/login";
        }
    }

    // lo comparten el login comun y el de google
    private String entrar(AuthResponseDTO result, HttpSession session) {
        if (Objects.equals(result.rol(), "DONANTE")) {
            DonanteResponse donante = service.getDonante(result.id());
            session.setAttribute("user",     donante.usuario());
            session.setAttribute("userId",   donante.id());
            session.setAttribute("userName", donante.usuario().username());
            session.setAttribute("donante",  donante);
            return "redirect:/donante";
        }
        BeneficiarioResponse beneficiario = service.getBeneficiario(result.id());
        session.setAttribute("user",         beneficiario.usuario());
        session.setAttribute("beneficiario", beneficiario);
        return "redirect:/beneficiario";
    }

    // bonus de la entrega 5 (SSO con social login): mandamos a la persona a google a elegir su
    // cuenta. state es un valor al azar que google devuelve tal cual: si no coincide, la vuelta
    // no la empezamos nosotros
    @GetMapping("/acceso/google")
    public String loginGoogle(HttpSession session) {
        if (googleClientId.isBlank())
            return "redirect:/acceso/login?google=no-configurado";

        String state = UUID.randomUUID().toString();
        session.setAttribute("googleState", state);

        return "redirect:" + UriComponentsBuilder
                .fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id",     "{clientId}")
                .queryParam("redirect_uri",  "{redirectUri}")
                .queryParam("response_type", "code")
                .queryParam("scope",         "{scope}")
                .queryParam("state",         "{state}")
                .queryParam("prompt",        "select_account")
                .encode()
                .buildAndExpand(googleClientId, googleRedirectUri, "openid email profile", state)
                .toUriString();
    }

    // google vuelve aca con el codigo. si el mail ya es de un donante o una entidad entra
    // directo; si no, va al registro con el nombre y el mail de google ya cargados
    @GetMapping("/login/oauth2/code/google")
    public String vueltaDeGoogle(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            HttpSession session,
            RedirectAttributes redirect
    ) {
        Object esperado = session.getAttribute("googleState");
        session.removeAttribute("googleState");

        if (error != null || code == null)
            return "redirect:/acceso/login?google=cancelado";
        if (esperado == null || !esperado.equals(state))
            return "redirect:/acceso/login?google=vencido";

        try {
            GoogleLoginDTO google = service.loginGoogle(code, googleRedirectUri);
            if (!Boolean.TRUE.equals(google.registrado())) {
                draft.empezarRegistroGoogle(google.mail(), google.nombre(), google.apellido());
                return "redirect:/acceso/register/donante";
            }

            // con google no hay usuario tipeado: el del token es el de la cuenta
            String username = jwtClaimsReader.leerClaims(google.sesion().accessToken()).getSubject();
            guardarSesion(google.sesion(), username, session);
            return entrar(google.sesion(), session);
        } catch (ServerDownException e) {
            log.error("Error entrando con google", e);
            redirect.addFlashAttribute("errorGoogle", "No pudimos completar el ingreso con Google. Probá de nuevo en un rato.");
        } catch (Exception e) {
            log.error("Error entrando con google", e);
            String motivo = MensajeError.paraUsuario(e, null);
            redirect.addFlashAttribute("errorGoogle", motivo == null
                    ? "No pudimos completar el ingreso con Google. Probá de nuevo en un rato."
                    : "No pudimos entrar con Google: " + motivo);
        }
        return "redirect:/acceso/login";
    }

    @GetMapping("/acceso/register/google/cancelar")
    public String cancelarRegistroGoogle() {
        draft.terminarRegistroGoogle();
        return "redirect:/acceso/register/donante";
    }


    @PostMapping("/acceso/register/donante")
    public String registerDonante(
            RegisterDonante request,
            HttpSession session,
            RedirectAttributes redirect
    ) {
        boolean registrado = false;
        try {
            draft.setDonData(request);
            DonanteRequestCreate alta = Objects.equals(request.tipo(), "humano") ? draft.toHumanoRequest() : draft.toJuridicoRequest();
            DonanteResponse donante = service.register(alta);
            registrado = true;
            // el usuario sale del alta y no del formulario: con google no se completa, lo arma el scope
            logUser(alta.usuario().username(), alta.usuario().contrasena(), session);
            if (draft.getGoogle() != null)
                draft.terminarRegistroGoogle();

            session.setAttribute("user",     donante.usuario());
            session.setAttribute("userId",   donante.id());
            session.setAttribute("userName", donante.usuario().username());
            session.setAttribute("donante",  donante);

            if(Objects.equals(donante.tipoDonante(), "HUMANO"))
                session.setAttribute("donanteNombre", donante.nombre() + " " + donante.apellido());
            else
                session.setAttribute("donanteNombre", donante.razonSocial());

            return "redirect:/donante";
        } catch (ServerDownException e) {
            redirect.addFlashAttribute("errorMessage", "los servidores se encuentran caidos, intente mas tarde");
            return "redirect:/acceso/register/donante";
        } catch (Exception e) {
            log.error("Error durante el registro de donante", e);
            if (registrado) {
                return "redirect:/acceso/login?registro=true";
            }
            redirect.addFlashAttribute("errorMessage",
                    MensajeError.paraUsuario(e, "No pudimos completar el registro. Revisá los datos y probá de nuevo."));
            return "redirect:/acceso/register/donante";
        }
    }

    @PostMapping("/acceso/register/beneficiario")
    public String registerBeneficiario(
            RegisterBeneficiario request,
            HttpSession session,
            RedirectAttributes redirect
    ) {
        boolean registrado = false;
        try {
            draft.setBenData(request);
            BeneficiarioRequestCreate alta = draft.toBeneficiarioRequest();
            BeneficiarioResponse beneficiario = service.register(alta);
            registrado = true;

            logUser(alta.usuario().username(), alta.usuario().contrasena(), session);
            if (draft.getGoogle() != null)
                draft.terminarRegistroGoogle();
            session.setAttribute("user",         beneficiario.usuario());
            session.setAttribute("beneficiario", beneficiario);

            return "redirect:/beneficiario";
        } catch (ServerDownException e) {
            redirect.addFlashAttribute("errorMessage", "los servidores se encuentran caidos, intente mas tarde");
            return "redirect:/acceso/register/beneficiario";
        } catch (BadRequestException e) {
            Pattern p = Pattern.compile("\\bgeoref\\b", Pattern.CASE_INSENSITIVE);
            // sigue caido georef
            if(p.matcher(e.getMessage()).find()) {
                redirect.addFlashAttribute("georefDown", true);
                    redirect.addFlashAttribute("errorMessage", "nuestro sistema de direccionamiento esta caido, por favor ingrese los datos manualmente");
            } else
                redirect.addFlashAttribute("errorMessage",
                        MensajeError.paraUsuario(e, "No pudimos completar el registro. Revisá los datos y probá de nuevo."));
            return "redirect:/acceso/register/beneficiario";
        } catch (Exception e) {
            log.error("Error durante el registro de entidad", e);
            if (registrado)
                return "redirect:/acceso/login?registro=true";
            redirect.addFlashAttribute("errorMessage",
                    MensajeError.paraUsuario(e, "No pudimos completar el registro. Revisá los datos y probá de nuevo."));
            return "redirect:/acceso/register/beneficiario";
        }
    }

    AuthResponseDTO logUser(String username, String password, HttpSession session) {
        AuthResponseDTO result = service.login(new LoginRequest(username, password));
        guardarSesion(result, username, session);
        return result;
    }

    private void guardarSesion(AuthResponseDTO result, String username, HttpSession session) {
        // al entrar cambiamos el id de la sesion (los datos se mantienen): asi un id que alguien
        // haya conseguido antes del login no sirve para usar la cuenta (session fixation)
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos)
            atributos.getRequest().changeSessionId();
        session.setAttribute("userName", username);
        session.setAttribute("accessToken", result.accessToken());
        session.setAttribute("refreshToken", result.refreshToken());
        String rol = jwtClaimsReader.leerClaims(result.accessToken())
                .get(JwtClaimsReader.CLAIM_ROL, String.class);
        session.setAttribute("rol", rol);
    }
}
