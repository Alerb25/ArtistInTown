package com.artsistintown.demo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.artsistintown.demo.dto.ArtistaConConciertos;
import com.artsistintown.demo.dto.ConciertosPorMes;
import com.artsistintown.demo.model.Concierto;

public interface ConciertoRepository extends JpaRepository<Concierto, Long> {

    // cada filtro se ignora si llega a null
    @Query("""
            select c from Concierto c
            where (:ciudad is null or lower(c.ciudad) = lower(:ciudad))
              and (:artistaId is null or c.artistaId = :artistaId)
              and (:artista is null or lower(c.nombreArtista) like lower(concat('%', :artista, '%')))
              and (:desde is null or c.fecha >= :desde)
              and (:hasta is null or c.fecha <= :hasta)
            """)
    Page<Concierto> filtrar(String ciudad, String artistaId, String artista, LocalDate desde, LocalDate hasta,
            Pageable pageable);

    List<Concierto> findByFechaGreaterThanEqual(LocalDate desde, Sort sort, Limit limit);

    List<Concierto> findByArtistaIdAndFechaGreaterThanEqualOrderByFechaAsc(String artistaId, LocalDate desde);

    Optional<Concierto> findFirstByArtistaId(String artistaId);

    Optional<Concierto> findBySeatgeekId(String seatgeekId);

    // artistas distintos con algun concierto (los artistas no se guardan en la BD)
    @Query("select count(distinct c.artistaId) from Concierto c")
    long contarArtistas();

    @Query("""
            select new com.artsistintown.demo.dto.ArtistaConConciertos(c.artistaId, max(c.nombreArtista), count(c))
            from Concierto c
            where c.fecha >= :desde
            group by c.artistaId
            order by count(c) desc, max(c.nombreArtista)
            """)
    List<ArtistaConConciertos> artistasConConciertosDesde(LocalDate desde, Limit limit);

    @Query("""
            select new com.artsistintown.demo.dto.ConciertosPorMes(year(c.fecha), month(c.fecha), count(c))
            from Concierto c
            group by year(c.fecha), month(c.fecha)
            order by year(c.fecha), month(c.fecha)
            """)
    List<ConciertosPorMes> conciertosPorMes();
}
