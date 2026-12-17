package com.bequian.gamerzone.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bequian.gamerzone.model.EstadoMarca;
import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.model.Usuario;

public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByEmpresaOrderByNombreAsc(Usuario empresa);

    List<Marca> findByEstadoOrderByNombreAsc(EstadoMarca estado);

    List<Marca> findAllByOrderByNombreAsc();

    long countByEstado(EstadoMarca estado);

    long countByEmpresa(Usuario empresa);

    // Al eliminar un evento, las marcas dejan de figurar como presentes en él
    @Modifying
    @Query(value = "delete from marca_evento where evento_id = :eventoId", nativeQuery = true)
    void quitarEvento(@Param("eventoId") Long eventoId);
}
