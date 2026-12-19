# Copyright (c) Sualeh Fatehi
# SPDX-License-Identifier: EPL-2.0

def symbol_for(cardinality):
  """Map `RelationshipCardinality` enum to Mermaid notation."""
  card_map = {
    'unknown':   '-',  # Default to 1:1 or adjust
    'zero_one':  '0-',
    'zero_many':  '>0-',
    'one_one':   '-',
    'one_many':  '>-',
    'many_many':  '>-<' # (bridge table implied)
  }
  return card_map.get(cardinality.name(), '||--o{')


print(crawl_info.header('#').replace('\r\n', '\n'), end='')
print()

for schema in catalog.getSchemas():

	tables = catalog.getTables(schema)
	if not tables:
		continue

	print()
	print()

	for table in tables:

		if table.hasRemarks():
			print(f'# {support.singleLineRemarks(table)}')
		print(f'"{table.getName()}" as {table.key().slug()}')
		print(f'# {table.getFullName()}')	
		print('------')

		for column in table.getColumns():
			col_name = f'"{column.getName()}"'
			col_type = f'"{column.getColumnDataType().getDatabaseSpecificTypeName()}{column.getWidth()}"'
			if column.hasDefaultValue():
				col_type = col_type + f'="{column.getDefaultValue()}"'
			modifiers = []
			if column.isPartOfPrimaryKey():
				modifiers.append('PK')
			elif column.isPartOfUniqueIndex():
				modifiers.append('UNIQUE')
			elif column.isPartOfIndex():
				modifiers.append('INDEX')
			if column.isNullable():
				modifiers.append('NULLABLE')
			if column.isAutoIncremented():
				modifiers.append('AUTOINCREMENT')
			for fk in support.tableReferences(column):
				cardinality = support.cardinality(fk)
				cardinality_symbol = symbol_for(cardinality)
				for column_reference in fk:
					if column_reference.getForeignKeyColumn().equals(column):
						ref_column = column_reference.getPrimaryKeyColumn()
						ref_table_slug = ref_column.getParent().key().slug()
						ref_col_name = ref_column.getName()
						modifiers.append(f'FK {cardinality_symbol} {ref_table_slug}."{ref_col_name}"')
			if column.hasRemarks():
				modifiers.append(f'  # {support.singleLineRemarks(column)}')
			col_mods = ' '.join(modifiers)

			print(f'  {col_name} {col_type}', end='')
			if col_mods:
				print(f' {col_mods}')
			else:
				print()

		print()
