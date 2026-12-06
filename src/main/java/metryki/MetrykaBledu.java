package metryki;

import java.util.List;

/**
 * Interfejs definiujący wspólną metodę obliczania błędu między sygnałem wzorcowym a wynikami algorytmu.
 */
public interface MetrykaBledu {
    String pobierzNazwe();
    double oblicz(List<Double> wzorzec, List<Double> wynikiAlgorytmu);
}