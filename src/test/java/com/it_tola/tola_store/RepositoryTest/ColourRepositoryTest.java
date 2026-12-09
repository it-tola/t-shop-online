package com.it_tola.tola_store.RepositoryTest;

import com.it_tola.tola_store.Repository.ColourRepository;
import com.it_tola.tola_store.common.entity.Colour;
import com.it_tola.tola_store.config.CacheTestConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;

@DataJpaTest
@Import(CacheTestConfig.class)
class ColourRepositoryTest {

    @Autowired
    private ColourRepository colourRepository;

    @Test
    void testFindByIsActiveTrue_ShouldNotReturnInactiveColours() {
        Colour activeColour = new Colour();
        activeColour.setIsActive(true);
        activeColour.setName("Active Colour");

        Colour inactiveColour = new Colour();
        inactiveColour.setIsActive(false);
        inactiveColour.setName("Inactive Colour");

        colourRepository.save(activeColour);
        colourRepository.save(inactiveColour);

        List<Colour> result = colourRepository.findByIsActiveTrue();

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Active Colour", result.getFirst().getName());
    }
}