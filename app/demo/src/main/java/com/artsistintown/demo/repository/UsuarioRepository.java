package com.artsistintown.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.artsistintown.demo.dto.ArtistaSeguido;
import com.artsistintown.demo.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRol(String rol);

    // busca por nombre o email; cada filtro se ignora si llega a null
    @Query("""
            select u from Usuario u
            where (:texto is null
                   or lower(u.nombreUsuario) like lower(concat('%', :texto, '%'))
                   or lower(u.email) like lower(concat('%', :texto, '%')))
              and (:rol is null or u.rol = :rol)
            """)
    Page<Usuario> filtrar(String texto, String rol, Pageable pageable);

    @Query("select count(u) from Usuario u join u.favoritos f where f = :artistaId")
    long contarSeguidores(String artistaId);

    @Query("""
            select new com.artsistintown.demo.dto.ArtistaSeguido(f, count(u))
            from Usuario u join u.favoritos f
            group by f
            order by count(u) desc, f
            """)
    List<ArtistaSeguido> masSeguidos(Limit limit);
}
