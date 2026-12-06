package metryki;

import java.util.List;

/**
 * Klasa obliczająca maksymalny błąd bezwzględny (MAXE - Maximum Absolute Error).
 * Pomija kroki, w których algorytm zgłosił brak wyniku (Double.NaN).
 */
public class BladMAXE implements MetrykaBledu {

    @Override
    public String pobierzNazwe() {
        return "MAXE";
    }

    @Override
    public double oblicz(List<Double> wzorzec, List<Double> wynikiAlgorytmu) {
        if (wzorzec == null || wynikiAlgorytmu == null || wzorzec.size() != wynikiAlgorytmu.size()) {
            throw new IllegalArgumentException("Listy wzorca i wyników muszą mieć taką samą długość!");
        }

        double maksymalnyBlad = 0.0;
        int liczbaPoprawnychKrokow = 0;

        for (int i = 0; i < wzorzec.size(); i++) {
            double yWzorzec = wzorzec.get(i);
            double yAlgorytm = wynikiAlgorytmu.get(i);

            // Liczymy błąd tylko wtedy, gdy algorytm wyznaczył wynik (nie jest NaN)
            if (!Double.isNaN(yAlgorytm) && !Double.isInfinite(yAlgorytm)) {
                double bladBezwzgledny = Math.abs(yWzorzec - yAlgorytm);
                if (bladBezwzgledny > maksymalnyBlad) {
                    maksymalnyBlad = bladBezwzgledny;
                }
                liczbaPoprawnychKrokow++;
            }
        }

        // Jeśli algorytm nie zwrócił ani jednego poprawnego wyniku w całej symulacji
        if (liczbaPoprawnychKrokow == 0) {
            return Double.NaN;
        }

        return maksymalnyBlad;
    }
}