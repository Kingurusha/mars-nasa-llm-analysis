package cz.cvut.fel.mars.servicedata.repository;

import cz.cvut.fel.mars.servicedata.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Integer> {

}
