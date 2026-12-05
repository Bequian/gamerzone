package com.bequian.gamerzone.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bequian.gamerzone.model.DenunciaComentario;

public interface DenunciaComentarioRepository extends JpaRepository<DenunciaComentario, Long> {

    boolean existsByComentarioIdAndUsuarioUsername(Long comentarioId, String username);

    long countByComentarioId(Long comentarioId);

    // Ids de los comentarios de un evento que el usuario ya denunció (para no mostrarle otra vez el botón)
    @Query("select d.comentario.id from DenunciaComentario d "
            + "where d.usuario.username = :username and d.comentario.evento.id = :eventoId")
    List<Long> findComentariosDenunciadosPor(@Param("eventoId") Long eventoId, @Param("username") String username);

    // [comentarioId, motivo, cantidad] para mostrar al moderador por qué fue denunciado cada comentario
    @Query("select d.comentario.id, d.motivo, count(d) from DenunciaComentario d group by d.comentario.id, d.motivo")
    List<Object[]> contarPorComentarioYMotivo();

    @Query("select count(distinct d.comentario.id) from DenunciaComentario d where d.comentario.estado = "
            + "com.bequian.gamerzone.model.EstadoComentario.PUBLICADO")
    long contarPublicadosDenunciados();

    // Cuando un moderador aprueba un comentario, sus denuncias quedan resueltas
    @Modifying
    @Query("delete from DenunciaComentario d where d.comentario.id = :comentarioId")
    void deleteByComentario(@Param("comentarioId") Long comentarioId);
}
