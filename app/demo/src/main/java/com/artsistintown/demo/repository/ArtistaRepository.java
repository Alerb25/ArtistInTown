package com.artsistintown.demo.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.artsistintown.demo.dto.ArtistaConConciertos;
import com.artsistintown.demo.model.Artista;

public interface ArtistaRepository extends JpaRepository<Artista, String> {

    // por parte del nombre; primero los que empiezan por el texto
    @Query("""
            select a from Artista a
            where lower(a.nombre) like lower(concat('%', :texto, '%'))
            order by case when lower(a.nombre) like lower(concat(:texto, '%')) then 0 else 1 end, a.nombre
            """)
    List<Artista> buscarPorNombre(String texto, Limit limit);

    List<Artista> findAllByOrderByNombreAsc(Limit limit);

    // sin cargar nunca o cargados antes de la fecha dada; los mas antiguos primero
    @Query("""
            select a.artistaId from Artista a
            where a.actualizadoEn is null or a.actualizadoEn < :antesDe
            order by a.actualizadoEn
            """)
    List<String> pendientesDeActualizar(LocalDateTime antesDe, Limit limit);

    // artistas con conciertos que aun no estan en el catalogo
    @Query("""
            select new com.artsistintown.demo.dto.ArtistaConConciertos(c.artistaId, max(c.nombreArtista), count(c))
            from Concierto c
            where c.artistaId not in (select a.artistaId from Artista a)
            group by c.artistaId
            """)
    List<ArtistaConConciertos> deConciertosSinCatalogo();
}
