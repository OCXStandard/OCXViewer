## 1. Helper

- [x] 1.1 Make `addCustomProperties` add a plain label at `column` and the button at `column + 1`, update its Javadoc; verify the button still opens the table on any page

## 2. Positions

- [x] 2.1 Panel: description spans one column, entry in columns 3/4 of the description row, remove it from the "Panel Topology and Geometry" row; verify on screen
- [x] 2.2 Plate, Stiffener, Seam: entry in columns 3/4 of the GUID row, above a GUID warning; verify on screen, including a file with an invalid GUID
- [x] 2.3 Material: new row below "Type"/"GUID"; verify on screen for an old and a metallic material
- [x] 2.4 BarSection: new row below "Short ID", row constraints consistent; verify on screen that the tabs keep their size
- [x] 2.5 Design view: new row below "Description"; Pillar: last row of the identification; verify on screen
- [x] 2.6 End cut, equipment, bracket: verify on screen that label and button line up with the columns

## 3. Finish

- [x] 3.1 CHANGELOG entry
- [x] 3.2 Run `mvn test` and `openspec validate inline-custom-properties --strict`
