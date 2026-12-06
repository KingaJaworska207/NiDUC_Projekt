import os
import pandas as pd
import matplotlib.pyplot as plt

# 1. Wczytanie pliku CSV wygenerowanego przez Javę
sciezka_csv = "wyniki/scenariusz1_przebieg.csv"
df = pd.read_csv(sciezka_csv)

# Utworzenie folderu na wykresy, jeśli jeszcze nie istnieje
os.makedirs("wykresy", exist_ok=True)

# Automatyczne wykrycie kolumn z algorytmami (wszystko poza pierwszymi 5 kolumnami)
kolumny_bazowe = ["Krok", "Wzorzec", "Kanal1", "Kanal2", "Kanal3"]
algorytmy = [kol for kol in df.columns if kol not in kolumny_bazowe]

# Pominięcie algorytmów, które są jeszcze puste (np. Wygladzajacy)
aktywne_algorytmy = [alg for alg in algorytmy if not df[alg].isna().all()]

# ---------------------------------------------------------
# 2. WYKRES 1: Sygnał wzorcowy vs wyniki algorytmów
# ---------------------------------------------------------
plt.figure(figsize=(10, 5))

# Sygnał wzorcowy jako czarna przerywana linia
plt.plot(df["Krok"], df["Wzorzec"], label="Wzorzec", color="black", linestyle="--", linewidth=2)

# Wyniki każdego aktywnego algorytmu
for alg in aktywne_algorytmy:
    plt.plot(df["Krok"], df[alg], label=alg, marker="o", markersize=4)

plt.title("Porównanie algorytmów głosujących z sygnałem wzorcowym")
plt.xlabel("Krok symulacji (t)")
plt.ylabel("Wartość sygnału")
plt.legend()
plt.grid(True, linestyle=":", alpha=0.7)

plt.savefig("wykresy/porownanie_algorytmow.png", dpi=300, bbox_inches="tight")
plt.close()

# ---------------------------------------------------------
# 3. WYKRES 2: Błąd bezwzględny w kolejnych krokach
# ---------------------------------------------------------
plt.figure(figsize=(10, 5))

for alg in aktywne_algorytmy:
    blad = (df[alg] - df["Wzorzec"]).abs()
    plt.plot(df["Krok"], blad, label=alg, marker="o", markersize=4)

plt.title("Błąd bezwzględny algorytmów w czasie")
plt.xlabel("Krok symulacji (t)")
plt.ylabel("Błąd |wynik - wzorzec|")
plt.legend()
plt.grid(True, linestyle=":", alpha=0.7)

plt.savefig("wykresy/bledy_w_czasie.png", dpi=300, bbox_inches="tight")
plt.close()

# ---------------------------------------------------------
# 4. TABELA Z WYNIKAMI (MSE, MAXE, Dostępność)
# ---------------------------------------------------------
wiersze = []
liczba_krokow = len(df)

for alg in aktywne_algorytmy:
    # Odrzucamy wiersze, w których algorytm nie osiągnął zgody (puste pola / NaN)
    poprawne = df.dropna(subset=[alg])

    roznica = (poprawne[alg] - poprawne["Wzorzec"]).abs()
    mse = (roznica ** 2).mean()
    maxe = roznica.max()
    dostepnosc = (len(poprawne) / liczba_krokow) * 100

    wiersze.append({
        "Algorytm": alg,
        "MSE": round(mse, 4),
        "MAXE": round(maxe, 4),
        "Dostepnosc (%)": round(dostepnosc, 2)
    })

tabela = pd.DataFrame(wiersze)

# Wyświetlenie w terminalu i zapis do pliku CSV
print("\n--- TABELA PODSUMOWUJĄCA ---")
print(tabela.to_string(index=False))

tabela.to_csv("wyniki/tabela_podsumowujaca.csv", index=False)
print("\nZapisano wykresy w folderze 'wykresy/' oraz tabelę w 'wyniki/tabela_podsumowujaca.csv'.")