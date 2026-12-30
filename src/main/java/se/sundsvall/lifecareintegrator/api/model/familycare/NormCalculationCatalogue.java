package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The norms, norm rows and types Lifecare offers for a normberäkning")
public class NormCalculationCatalogue {

	@Schema(description = "The norms")
	private List<NormCalculationCatalogueEntry> norms;

	@Schema(description = "The calculation's norm rows, named with their monthly amount")
	private List<NormCalculationCatalogueEntry> normRows;

	@Schema(description = "The income types")
	private List<NormCalculationCatalogueEntry> incomeTypes;

	@Schema(description = "The expense types")
	private List<NormCalculationCatalogueEntry> expenseTypes;

	@Schema(description = "The special expense types")
	private List<NormCalculationCatalogueEntry> specialExpenseTypes;

	public static NormCalculationCatalogue create() {
		return new NormCalculationCatalogue();
	}

	public List<NormCalculationCatalogueEntry> getNorms() {
		return norms;
	}

	public void setNorms(final List<NormCalculationCatalogueEntry> norms) {
		this.norms = norms;
	}

	public NormCalculationCatalogue withNorms(final List<NormCalculationCatalogueEntry> norms) {
		this.norms = norms;
		return this;
	}

	public List<NormCalculationCatalogueEntry> getNormRows() {
		return normRows;
	}

	public void setNormRows(final List<NormCalculationCatalogueEntry> normRows) {
		this.normRows = normRows;
	}

	public NormCalculationCatalogue withNormRows(final List<NormCalculationCatalogueEntry> normRows) {
		this.normRows = normRows;
		return this;
	}

	public List<NormCalculationCatalogueEntry> getIncomeTypes() {
		return incomeTypes;
	}

	public void setIncomeTypes(final List<NormCalculationCatalogueEntry> incomeTypes) {
		this.incomeTypes = incomeTypes;
	}

	public NormCalculationCatalogue withIncomeTypes(final List<NormCalculationCatalogueEntry> incomeTypes) {
		this.incomeTypes = incomeTypes;
		return this;
	}

	public List<NormCalculationCatalogueEntry> getExpenseTypes() {
		return expenseTypes;
	}

	public void setExpenseTypes(final List<NormCalculationCatalogueEntry> expenseTypes) {
		this.expenseTypes = expenseTypes;
	}

	public NormCalculationCatalogue withExpenseTypes(final List<NormCalculationCatalogueEntry> expenseTypes) {
		this.expenseTypes = expenseTypes;
		return this;
	}

	public List<NormCalculationCatalogueEntry> getSpecialExpenseTypes() {
		return specialExpenseTypes;
	}

	public void setSpecialExpenseTypes(final List<NormCalculationCatalogueEntry> specialExpenseTypes) {
		this.specialExpenseTypes = specialExpenseTypes;
	}

	public NormCalculationCatalogue withSpecialExpenseTypes(final List<NormCalculationCatalogueEntry> specialExpenseTypes) {
		this.specialExpenseTypes = specialExpenseTypes;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationCatalogue that = (NormCalculationCatalogue) o;
		return Objects.equals(norms, that.norms)
			&& Objects.equals(normRows, that.normRows)
			&& Objects.equals(incomeTypes, that.incomeTypes)
			&& Objects.equals(expenseTypes, that.expenseTypes)
			&& Objects.equals(specialExpenseTypes, that.specialExpenseTypes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(norms, normRows, incomeTypes, expenseTypes, specialExpenseTypes);
	}

	@Override
	public String toString() {
		return "NormCalculationCatalogue{" +
			"norms=" + norms +
			", normRows=" + normRows +
			", incomeTypes=" + incomeTypes +
			", expenseTypes=" + expenseTypes +
			", specialExpenseTypes=" + specialExpenseTypes +
			'}';
	}
}
