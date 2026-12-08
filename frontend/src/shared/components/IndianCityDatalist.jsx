import { indianCities } from '../data/indianCities.js'

export default function IndianCityDatalist({ id }) {
  return (
    <datalist id={id}>
      {indianCities.map((city) => <option key={city} value={city} />)}
    </datalist>
  )
}
