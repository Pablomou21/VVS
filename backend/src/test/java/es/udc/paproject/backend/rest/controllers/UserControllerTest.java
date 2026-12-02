package es.udc.paproject.backend.rest.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import es.udc.paproject.backend.model.entities.User;
import es.udc.paproject.backend.model.exceptions.DuplicateInstanceException;
import es.udc.paproject.backend.model.exceptions.IncorrectLoginException;
import es.udc.paproject.backend.model.exceptions.IncorrectPasswordException;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.services.UserService;
import es.udc.paproject.backend.rest.common.JwtGenerator;
import es.udc.paproject.backend.rest.common.JwtInfo;
import es.udc.paproject.backend.testutil.RestUnitTestSupport;
import net.jqwik.api.Arbitraries;

/**
 * Pruebas de unidad (caja negra, dinámicas) de UserController.
 *
 * UserService y JwtGenerator se sustituyen por mocks: el token que se devuelve es el que fija el mock, y lo que se
 * comprueba es que el controlador lo pide con los datos correctos y lo devuelve. Los atributos userId y serviceToken,
 * que en la aplicación pone JwtFilter, se añaden directamente a la petición.
 */
@ExtendWith(MockitoExtension.class)
public class UserControllerTest {

    private static final String TOKEN = "token-de-prueba";
    private static final Long USER_ID = 5L;
    private static final String SIXTY = "a".repeat(60);
    private static final String SIXTY_ONE = "a".repeat(61);

    @Mock
    private UserService userService;

    @Mock
    private JwtGenerator jwtGenerator;

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        MessageSource messageSource = RestUnitTestSupport.messageSource();
        UserController controller = new UserController();
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "jwtGenerator", jwtGenerator);
        ReflectionTestUtils.setField(controller, "messageSource", messageSource);
        mockMvc = RestUnitTestSupport.mockMvc(controller, messageSource);
    }

    private static User user(Long id, String userName, User.RoleType role) {
        User user = new User(userName, "cifrada", "Ana", "Pérez", "ana@udc.es");
        user.setId(id);
        user.setRole(role);
        return user;
    }

    private static String userBody(String userName, String password, String firstName, String lastName, String email) {
        StringBuilder body = new StringBuilder("{");
        appendField(body, "userName", userName);
        appendField(body, "password", password);
        appendField(body, "firstName", firstName);
        appendField(body, "lastName", lastName);
        appendField(body, "email", email);
        if (body.length() > 1) {
            body.setLength(body.length() - 1);
        }
        return body.append("}").toString();
    }

    // Los campos null se omiten del JSON (campo ausente)
    private static void appendField(StringBuilder body, String name, String value) {
        if (value != null) {
            body.append('"').append(name).append("\": \"").append(value).append("\",");
        }
    }

    private static String validSignUpBody(String userName) {
        return userBody(userName, "secreta", "Ana", "Pérez", "ana@udc.es");
    }

    /** El mock de signUp hace lo mismo que el servicio real con la entidad: le asigna id y rol USER. */
    private void signUpAssigns(Long id) throws Exception {
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(id);
            user.setRole(User.RoleType.USER);
            return null;
        }).when(userService).signUp(any(User.class));
        lenient().when(jwtGenerator.generate(any(JwtInfo.class))).thenReturn(TOKEN);
    }

    private ResultActions signUp(String body) throws Exception {
        return mockMvc.perform(post("/users/signUp").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(post("/users/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions updateProfile(Long pathId, String body) throws Exception {
        return mockMvc.perform(put("/users/" + pathId).requestAttr("userId", USER_ID)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions changePassword(Long pathId, String body) throws Exception {
        return mockMvc.perform(post("/users/" + pathId + "/changePassword").requestAttr("userId", USER_ID)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String passwordsBody(String oldPassword, String newPassword) {
        return "{\"oldPassword\": \"" + oldPassword + "\", \"newPassword\": \"" + newPassword + "\"}";
    }

    // ---------- POST /users/signUp ----------

    // Partición válida: alta correcta -> 201 Created
    @Test
    public void signUpReturnsCreated() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("ana")).andExpect(status().isCreated());
    }

    // Partición válida: la respuesta incluye el token generado
    @Test
    public void signUpReturnsServiceToken() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("ana")).andExpect(jsonPath("$.serviceToken").value(TOKEN));
    }

    // Partición válida: la respuesta incluye el rol asignado por el servicio
    @Test
    public void signUpReturnsUserWithUserRole() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("ana")).andExpect(jsonPath("$.user.role").value("USER"));
    }

    // Partición válida: la respuesta nunca incluye la contraseña
    @Test
    public void signUpDoesNotReturnPassword() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("ana")).andExpect(jsonPath("$.user.password").doesNotExist());
    }

    // Partición válida: el token se genera con el id y el rol del usuario creado
    @Test
    public void signUpGeneratesTokenWithUserIdAndRole() throws Exception {
        Long id = Arbitraries.longs().between(1, 999).sample();
        signUpAssigns(id);

        signUp(validSignUpBody("ana"));

        verify(jwtGenerator).generate(argThat(info -> id.equals(info.getUserId()) && "USER".equals(info.getRole())));
    }

    // Partición válida: el nombre de usuario se guarda sin espacios a los lados
    @Test
    public void signUpTrimsUserName() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("  ana  "));

        verify(userService).signUp(argThat(user -> "ana".equals(user.getUserName())));
    }

    // La cabecera Location debería apuntar al recurso creado (/users/{id}). FALLA: el controlador la construye a partir
    // de la URI de la petición (fromCurrentRequest), así que apunta a /users/signUp/{id}, que no es ningún recurso
    @Test
    public void signUpReturnsLocationOfCreatedUser() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody("ana")).andExpect(header().string("Location", "http://localhost/users/" + USER_ID));
    }

    // Valor frontera válido: nombre de usuario de 60 caracteres -> 201
    @Test
    public void signUpWithSixtyCharacterUserNameReturnsCreated() throws Exception {
        signUpAssigns(USER_ID);

        signUp(validSignUpBody(SIXTY)).andExpect(status().isCreated());
    }

    // Valor frontera inválido: nombre de usuario de 61 caracteres -> el error de campo indica userName
    @Test
    public void signUpWithSixtyOneCharacterUserNameReturnsUserNameFieldError() throws Exception {
        signUp(validSignUpBody(SIXTY_ONE)).andExpect(jsonPath("$.fieldErrors[0].fieldName").value("userName"));
    }

    // Valor frontera inválido: nombre de pila de 61 caracteres -> 400
    @Test
    public void signUpWithSixtyOneCharacterFirstNameReturnsBadRequest() throws Exception {
        signUp(userBody("ana", "secreta", SIXTY_ONE, "Pérez", "ana@udc.es")).andExpect(status().isBadRequest());
    }

    // Partición inválida: email sin formato de email -> el error de campo indica email
    @Test
    public void signUpWithInvalidEmailReturnsEmailFieldError() throws Exception {
        signUp(userBody("ana", "secreta", "Ana", "Pérez", "no-es-un-email"))
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("email"));
    }

    // Partición inválida: sin contraseña (obligatoria en el alta) -> el error de campo indica password
    @Test
    public void signUpWithoutPasswordReturnsPasswordFieldError() throws Exception {
        signUp(userBody("ana", null, "Ana", "Pérez", "ana@udc.es"))
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("password"));
    }

    // Partición inválida: cuerpo vacío -> un error por cada uno de los 5 campos obligatorios
    @Test
    public void signUpWithEmptyBodyReturnsFiveFieldErrors() throws Exception {
        signUp("{}").andExpect(jsonPath("$.fieldErrors.length()").value(5));
    }

    // Partición inválida: datos inválidos -> no se llama al servicio
    @Test
    public void signUpWithInvalidDataDoesNotCallService() throws Exception {
        signUp("{}");

        verifyNoInteractions(userService);
    }

    // Partición inválida: usuario duplicado -> 400
    @Test
    public void signUpDuplicateUserReturnsBadRequest() throws Exception {
        doThrow(new DuplicateInstanceException("project.entities.user", "ana")).when(userService).signUp(any());

        signUp(validSignUpBody("ana")).andExpect(status().isBadRequest());
    }

    // Partición inválida: usuario duplicado -> mensaje con la entidad traducida y el nombre
    @Test
    public void signUpDuplicateUserReturnsDuplicateMessage() throws Exception {
        doThrow(new DuplicateInstanceException("project.entities.user", "ana")).when(userService).signUp(any());

        signUp(validSignUpBody("ana")).andExpect(jsonPath("$.globalError").value("user 'ana' already exists"));
    }

    // ---------- POST /users/login ----------

    // Partición válida: credenciales correctas -> 200
    @Test
    public void loginReturnsOk() throws Exception {
        when(userService.login("ana", "secreta")).thenReturn(user(USER_ID, "ana", User.RoleType.USER));
        when(jwtGenerator.generate(any())).thenReturn(TOKEN);

        login("{\"userName\": \"ana\", \"password\": \"secreta\"}").andExpect(status().isOk());
    }

    // Partición válida: CLERK -> el usuario devuelto lleva el rol CLERK
    @Test
    public void loginAsClerkReturnsClerkRole() throws Exception {
        when(userService.login("taquilla", "secreta")).thenReturn(user(USER_ID, "taquilla", User.RoleType.CLERK));
        when(jwtGenerator.generate(any())).thenReturn(TOKEN);

        login("{\"userName\": \"taquilla\", \"password\": \"secreta\"}")
            .andExpect(jsonPath("$.user.role").value("CLERK"));
    }

    // Partición válida: la respuesta incluye el token generado
    @Test
    public void loginReturnsServiceToken() throws Exception {
        when(userService.login("ana", "secreta")).thenReturn(user(USER_ID, "ana", User.RoleType.USER));
        when(jwtGenerator.generate(any())).thenReturn(TOKEN);

        login("{\"userName\": \"ana\", \"password\": \"secreta\"}").andExpect(jsonPath("$.serviceToken").value(TOKEN));
    }

    // Partición válida: el nombre de usuario llega al servicio sin espacios a los lados
    @Test
    public void loginTrimsUserName() throws Exception {
        when(userService.login("ana", "secreta")).thenReturn(user(USER_ID, "ana", User.RoleType.USER));
        when(jwtGenerator.generate(any())).thenReturn(TOKEN);

        login("{\"userName\": \"  ana \", \"password\": \"secreta\"}");

        verify(userService).login("ana", "secreta");
    }

    // Partición inválida: credenciales incorrectas -> 404
    @Test
    public void loginWithIncorrectCredentialsReturnsNotFound() throws Exception {
        when(userService.login(anyString(), anyString())).thenThrow(new IncorrectLoginException("ana", "mala"));

        login("{\"userName\": \"ana\", \"password\": \"mala\"}").andExpect(status().isNotFound());
    }

    // Partición inválida: credenciales incorrectas -> mensaje de IncorrectLoginException
    @Test
    public void loginWithIncorrectCredentialsReturnsIncorrectLoginMessage() throws Exception {
        when(userService.login(anyString(), anyString())).thenThrow(new IncorrectLoginException("ana", "mala"));

        login("{\"userName\": \"ana\", \"password\": \"mala\"}")
            .andExpect(jsonPath("$.globalError").value("incorrect user or password"));
    }

    // Partición inválida: sin contraseña -> el error de campo indica password
    @Test
    public void loginWithoutPasswordReturnsPasswordFieldError() throws Exception {
        login("{\"userName\": \"ana\"}").andExpect(jsonPath("$.fieldErrors[0].fieldName").value("password"));
    }

    // Partición inválida: userName explícitamente null -> debería devolver el error de validación de @NotNull sobre
    // userName, igual que cuando falta el campo. FALLA: LoginParamsDto.setUserName hace userName.trim() sin comprobar
    // null, Jackson recibe una NullPointerException y la petición se rechaza como JSON ilegible, sin fieldErrors
    @Test
    public void loginWithNullUserNameReturnsUserNameFieldError() throws Exception {
        login("{\"userName\": null, \"password\": \"secreta\"}")
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("userName"));
    }

    // ---------- POST /users/loginFromServiceToken ----------

    // Partición válida: token válido (atributos puestos por JwtFilter) -> se devuelve el mismo token
    @Test
    public void loginFromServiceTokenReturnsSameToken() throws Exception {
        when(userService.loginFromId(USER_ID)).thenReturn(user(USER_ID, "ana", User.RoleType.USER));

        mockMvc.perform(post("/users/loginFromServiceToken").requestAttr("userId", USER_ID)
                .requestAttr("serviceToken", TOKEN))
            .andExpect(jsonPath("$.serviceToken").value(TOKEN));
    }

    // Partición válida: no se genera un token nuevo
    @Test
    public void loginFromServiceTokenDoesNotGenerateToken() throws Exception {
        when(userService.loginFromId(USER_ID)).thenReturn(user(USER_ID, "ana", User.RoleType.USER));

        mockMvc.perform(post("/users/loginFromServiceToken").requestAttr("userId", USER_ID)
            .requestAttr("serviceToken", TOKEN));

        verifyNoInteractions(jwtGenerator);
    }

    // Partición inválida: el usuario del token ya no existe -> 404
    @Test
    public void loginFromServiceTokenOfNonExistentUserReturnsNotFound() throws Exception {
        when(userService.loginFromId(USER_ID)).thenThrow(new InstanceNotFoundException("project.entities.user", USER_ID));

        mockMvc.perform(post("/users/loginFromServiceToken").requestAttr("userId", USER_ID)
                .requestAttr("serviceToken", TOKEN))
            .andExpect(status().isNotFound());
    }

    // ---------- PUT /users/{id} (updateProfile) ----------

    // Partición válida: el propio usuario actualiza su perfil (sin userName ni password, no se exigen) -> 200
    @Test
    public void updateOwnProfileReturnsOk() throws Exception {
        when(userService.updateProfile(USER_ID, "Eva", "Gil", "eva@udc.es"))
            .thenReturn(user(USER_ID, "ana", User.RoleType.USER));

        updateProfile(USER_ID, userBody(null, null, "Eva", "Gil", "eva@udc.es")).andExpect(status().isOk());
    }

    // Partición válida: la respuesta es el usuario devuelto por el servicio
    @Test
    public void updateOwnProfileReturnsUpdatedUser() throws Exception {
        User updated = user(USER_ID, "ana", User.RoleType.USER);
        updated.setFirstName("Eva");
        when(userService.updateProfile(USER_ID, "Eva", "Gil", "eva@udc.es")).thenReturn(updated);

        updateProfile(USER_ID, userBody(null, null, "Eva", "Gil", "eva@udc.es"))
            .andExpect(jsonPath("$.firstName").value("Eva"));
    }

    // Partición válida: los datos se pasan al servicio sin espacios a los lados
    @Test
    public void updateProfileTrimsData() throws Exception {
        when(userService.updateProfile(USER_ID, "Eva", "Gil", "eva@udc.es"))
            .thenReturn(user(USER_ID, "ana", User.RoleType.USER));

        updateProfile(USER_ID, userBody(null, null, " Eva ", " Gil", "eva@udc.es "));

        verify(userService).updateProfile(USER_ID, "Eva", "Gil", "eva@udc.es");
    }

    // Partición inválida: id de la ruta distinto del usuario del token -> 403
    @Test
    public void updateOtherUserProfileReturnsForbidden() throws Exception {
        Long otherId = Arbitraries.longs().between(USER_ID + 1, Long.MAX_VALUE).sample();

        updateProfile(otherId, userBody(null, null, "Eva", "Gil", "eva@udc.es")).andExpect(status().isForbidden());
    }

    // Partición inválida: id distinto -> mensaje de PermissionException
    @Test
    public void updateOtherUserProfileReturnsPermissionMessage() throws Exception {
        updateProfile(USER_ID + 1, userBody(null, null, "Eva", "Gil", "eva@udc.es"))
            .andExpect(jsonPath("$.globalError").value("operation not permitted"));
    }

    // Partición de idioma: el mensaje de PermissionException en español
    @Test
    public void updateOtherUserProfileReturnsSpanishPermissionMessage() throws Exception {
        mockMvc.perform(put("/users/" + (USER_ID + 1)).requestAttr("userId", USER_ID).locale(new Locale("es"))
                .contentType(MediaType.APPLICATION_JSON).content(userBody(null, null, "Eva", "Gil", "eva@udc.es")))
            .andExpect(jsonPath("$.globalError").value("operación no permitida"));
    }

    // Partición inválida: id distinto -> no se llama al servicio
    @Test
    public void updateOtherUserProfileDoesNotCallService() throws Exception {
        updateProfile(USER_ID + 1, userBody(null, null, "Eva", "Gil", "eva@udc.es"));

        verifyNoInteractions(userService);
    }

    // Valor frontera válido: apellido de 60 caracteres -> 200
    @Test
    public void updateProfileWithSixtyCharacterLastNameReturnsOk() throws Exception {
        when(userService.updateProfile(USER_ID, "Eva", SIXTY, "eva@udc.es"))
            .thenReturn(user(USER_ID, "ana", User.RoleType.USER));

        updateProfile(USER_ID, userBody(null, null, "Eva", SIXTY, "eva@udc.es")).andExpect(status().isOk());
    }

    // Valor frontera inválido: apellido de 61 caracteres -> el error de campo indica lastName
    @Test
    public void updateProfileWithSixtyOneCharacterLastNameReturnsLastNameFieldError() throws Exception {
        updateProfile(USER_ID, userBody(null, null, "Eva", SIXTY_ONE, "eva@udc.es"))
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("lastName"));
    }

    // Valor frontera inválido: nombre vacío -> el error de campo indica firstName
    @Test
    public void updateProfileWithEmptyFirstNameReturnsFirstNameFieldError() throws Exception {
        updateProfile(USER_ID, userBody(null, null, "", "Gil", "eva@udc.es"))
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("firstName"));
    }

    // Partición inválida: email inválido -> 400
    @Test
    public void updateProfileWithInvalidEmailReturnsBadRequest() throws Exception {
        updateProfile(USER_ID, userBody(null, null, "Eva", "Gil", "eva.udc.es")).andExpect(status().isBadRequest());
    }

    // Partición inválida: usuario inexistente -> 404
    @Test
    public void updateProfileOfNonExistentUserReturnsNotFound() throws Exception {
        when(userService.updateProfile(any(), any(), any(), any()))
            .thenThrow(new InstanceNotFoundException("project.entities.user", USER_ID));

        updateProfile(USER_ID, userBody(null, null, "Eva", "Gil", "eva@udc.es")).andExpect(status().isNotFound());
    }

    // ---------- POST /users/{id}/changePassword ----------

    // Partición válida: cambio de la propia contraseña -> 204 No Content
    @Test
    public void changeOwnPasswordReturnsNoContent() throws Exception {
        changePassword(USER_ID, passwordsBody("vieja", "nueva")).andExpect(status().isNoContent());
    }

    // Partición válida: las contraseñas llegan sin cambios al servicio
    @Test
    public void changeOwnPasswordPassesPasswordsToService() throws Exception {
        changePassword(USER_ID, passwordsBody("vieja", "nueva"));

        verify(userService).changePassword(USER_ID, "vieja", "nueva");
    }

    // Partición inválida: id de la ruta distinto del usuario del token -> 403
    @Test
    public void changeOtherUserPasswordReturnsForbidden() throws Exception {
        changePassword(USER_ID + 1, passwordsBody("vieja", "nueva")).andExpect(status().isForbidden());
    }

    // Partición inválida: id distinto -> no se llama al servicio
    @Test
    public void changeOtherUserPasswordDoesNotCallService() throws Exception {
        changePassword(USER_ID + 1, passwordsBody("vieja", "nueva"));

        verifyNoInteractions(userService);
    }

    // Partición inválida: contraseña antigua incorrecta -> 404
    @Test
    public void changePasswordWithIncorrectOldPasswordReturnsNotFound() throws Exception {
        doThrow(new IncorrectPasswordException()).when(userService).changePassword(USER_ID, "mala", "nueva");

        changePassword(USER_ID, passwordsBody("mala", "nueva")).andExpect(status().isNotFound());
    }

    // Partición inválida: contraseña antigua incorrecta -> mensaje de IncorrectPasswordException
    @Test
    public void changePasswordWithIncorrectOldPasswordReturnsIncorrectPasswordMessage() throws Exception {
        doThrow(new IncorrectPasswordException()).when(userService).changePassword(USER_ID, "mala", "nueva");

        changePassword(USER_ID, passwordsBody("mala", "nueva"))
            .andExpect(jsonPath("$.globalError").value("Incorrect password"));
    }

    // Valor frontera válido: contraseña nueva de 60 caracteres -> 204
    @Test
    public void changePasswordToSixtyCharactersReturnsNoContent() throws Exception {
        changePassword(USER_ID, passwordsBody("vieja", SIXTY)).andExpect(status().isNoContent());
    }

    // Valor frontera inválido: contraseña nueva de 61 caracteres -> el error de campo indica newPassword
    @Test
    public void changePasswordToSixtyOneCharactersReturnsNewPasswordFieldError() throws Exception {
        changePassword(USER_ID, passwordsBody("vieja", SIXTY_ONE))
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("newPassword"));
    }

    // Valor frontera inválido: contraseña nueva vacía -> 400
    @Test
    public void changePasswordToEmptyReturnsBadRequest() throws Exception {
        changePassword(USER_ID, passwordsBody("vieja", "")).andExpect(status().isBadRequest());
    }

    // Partición inválida: sin contraseña antigua -> el error de campo indica oldPassword
    @Test
    public void changePasswordWithoutOldPasswordReturnsOldPasswordFieldError() throws Exception {
        changePassword(USER_ID, "{\"newPassword\": \"nueva\"}")
            .andExpect(jsonPath("$.fieldErrors[0].fieldName").value("oldPassword"));
    }

}
