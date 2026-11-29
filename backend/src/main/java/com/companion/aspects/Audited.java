package com.companion.aspects;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca uma ação que deve ficar registrada na auditoria (quem fez, o quê,
 * sobre qual item, quando e se deu certo). Quem registra é o
 * {@link AuditAspect}; o método anotado não precisa fazer nada.
 *
 * <pre>
 * &#64;Audited(action = "ALTERAR_STATUS_USUARIO", target = "USUARIO")
 * public UserAdminResponseDTO changeStatus(&#64;PathVariable Long id, ...)
 * </pre>
 *
 * O id do item é o primeiro parâmetro Long do método (o id da URL).
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    /** Nome da ação, em maiúsculas (ex.: "EXCLUIR_USUARIO"). */
    String action();

    /** Tipo do item afetado (ex.: "USUARIO", "DENUNCIA"). Vazio quando não há item. */
    String target() default "";
}
