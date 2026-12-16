############################################################################
# Makefile - Relatório Técnico Parcial (6 Meses) — SIGEA
# UFS • DCOMP • DEN — Matheus Araujo Pereira
############################################################################

FILENAME = relatorio_tecnico_parcial_6_meses

all: $(FILENAME).pdf

$(FILENAME).pdf: $(FILENAME).tex Pre_Textual/*.tex Conteudo/*.tex Bibliografia.bib
	pdflatex -interaction=nonstopmode $(FILENAME).tex
	bibtex $(FILENAME)
	pdflatex -interaction=nonstopmode $(FILENAME).tex
	pdflatex -interaction=nonstopmode $(FILENAME).tex
	pdflatex -interaction=nonstopmode $(FILENAME).tex

clean:
	rm -f *.ps *.dvi *.aux *.toc *.idx *.ind *.ilg *.log *.out *.brf *.blg *.bbl *.loa *.loc *.lof *.lot *.loq *.fls *.fdb_latexmk *.synctex.gz Conteudo/*.aux Pre_Textual/*.aux

distclean: clean
	rm -f $(FILENAME).pdf
