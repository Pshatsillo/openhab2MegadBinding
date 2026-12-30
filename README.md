# MegaD Binding

The MegaD Binding integrates MegaD Ethernet controllers and their expansion boards with openHAB.
It controls digital inputs and outputs, reads onboard and connected sensors, drives RGB and dimmer outputs, and communicates with RS-485/Modbus devices such as electricity meters, wind sensors, and HVAC controllers.

The binding uses HTTP to communicate with a controller and registers an HTTP callback endpoint at `/megad` on the openHAB web server so that the controller can report input and sensor events.

Additional device-specific notes and historical information are available in the [project wiki](https://github.com/Pshatsillo/openhab2MegadBinding/wiki).

## Supported Things

| Thing Type | ID | Description |
|------------|----|-------------|
| Bridge | `device` | A MegaD controller. Child things connect to the controller through this bridge. |
| Thing | `port` | A port, input, output, or sensor exposed by the controller. Channels are created dynamically from the port mode and type reported by the controller. |
| Thing | `rgb` | An RGB output controlled through three MegaD ports, including ports on extender boards. |
| Thing | `rs485` | An RS-485 or Modbus device connected to the controller. |

## Discovery

MegaD controllers supporting UDP discovery can be found automatically with a scan.
The controller must be reachable on the local network and UDP broadcast must be allowed.
Discovered controllers are added as `device` bridges with their hostname or IP address filled in.
The controller password still needs to be configured manually if it differs from the default `sec`.

Ports of configured controllers are discovered in the background once the controller bridge is online.
Ports excluded in the controller configuration, unconfigured ports, and ports using the `SCL` mode are not discovered.
Port things can also be created manually.

## Binding Configuration

The binding has no global configuration.
It requires the openHAB HTTP service, which is part of the standard openHAB runtime, and registers the callback endpoint `/megad`.

## Thing Configuration

### MegaD Controller (`device`)

| Parameter  | Type    | Required | Default   | Description |
|------------|---------|----------|-----------|-------------|
| `hostname` | text    | yes      | `localhost` | Hostname or IP address of the MegaD controller. Prefer a numeric IP address so incoming callback requests can be matched to the controller. |
| `password` | text    | yes      | `sec`     | Password used in MegaD HTTP requests (`http://<hostname>/<password>/`). |
| `ping`     | boolean | yes      | `true`    | Poll the controller for availability and port states. The controller is marked offline only after the configured number of consecutive failures. |
| `timeout`  | integer | no       | `300`     | HTTP request timeout in milliseconds. Increase it when the controller is busy and drops short requests. Minimum value is `50`. |
| `failLimit` | integer | no      | `3`       | Number of consecutive unanswered polls before the controller is marked offline. Minimum value is `1`. |
| `setup`    | boolean | yes      | `true`    | Automatically configure the controller to send callbacks to the openHAB server when the controller is on the same subnet. |

When `setup` is enabled, the binding updates the controller server address (`sip`), callback script type (`sct=megad`), and server type (`srvt=0`) using the detected openHAB network address and HTTP port.
If automatic setup is not possible, configure the callback URL manually in the controller to `http://<openhab-host>:<port>/megad`.

### Port (`port`)

| Parameter | Type    | Required | Default | Description |
|-----------|---------|----------|---------|-------------|
| `port`    | integer | yes      | `0`     | MegaD port number. |
| `refresh` | integer | yes      | `30`    | Polling interval in seconds. `0` disables periodic polling. Minimum value is `0`. |

The channels of a port depend on the port type and mode configured in the MegaD controller, for example input, output, PWM/dimmer, DS2413, 1-Wire, I2C, or analog input.
Dedicated channels created for a port can be extended with additional custom channels declared in the thing definition.

### RGB Controller (`rgb`)

| Parameter | Type    | Required | Default | Description |
|-----------|---------|----------|---------|-------------|
| `red`     | text    | yes      | `0`     | Port controlling the red channel. Use the port number, or the `<extender>e<port>` notation such as `1e2` for an extender port. |
| `green`   | text    | yes      | `0`     | Port controlling the green channel. |
| `blue`    | text    | yes      | `0`     | Port controlling the blue channel. |
| `refresh` | integer | yes      | `30`    | Polling interval in seconds. `0` disables periodic polling. Minimum value is `0`. |

### RS-485 Device (`rs485`)

| Parameter | Type    | Required | Default | Description |
|-----------|---------|----------|---------|-------------|
| `type`    | text    | yes      | -       | Device protocol: `sdm120`, `dds238`, `wbmap6s`, `midea`, `winddir`, `windanemometer`, or `glthtemphum`. |
| `address` | text    | yes      | `01`    | Modbus address of the device. |
| `refresh` | integer | yes      | `30`    | Polling interval in seconds. `0` disables periodic polling. Minimum value is `0`. |

## Channels

### Controller Channels

These channels are created on the `device` bridge:

| Channel ID | Type                     | Description |
|------------|--------------------------|-------------|
| `st`       | Trigger                  | Triggered when the MegaD controller reports that it has started. |
| `flash`    | Switch                   | Start a firmware upgrade of the controller. |
| `progress` | String                   | Progress of the firmware upgrade. |
| `status`   | String                   | Status of configuration and firmware operations. |
| `writeconf` | Switch                  | Write the current configuration to the controller. |
| `readconf` | Switch                   | Read the configuration from the controller. |
| `tget`     | Number:Temperature       | Internal controller temperature, when reported by the controller. |

### Port Channels

The following channel types are used by `port` things. Only the channels matching the configured MegaD port type and mode are created.

| Channel ID | Item Type | Description |
|------------|-----------|-------------|
| `in` | Switch | Digital input |
| `incount` | Number | Input press counter |
| `out` | Switch | Digital output |
| `dimmer` | Dimmer | Dimmer output |
| `pwm` | Number | Raw PWM output value |
| `ds2413a`, `ds2413b` | Switch | Outputs A and B of a DS2413 expander |
| `click` | Trigger | Click event |
| `longpress` | Trigger | Long press event |
| `contact` | Contact | Input represented as a contact (ON = closed, OFF = open) |
| `temp`, `1wtemp`, `onewire` | Number:Temperature | Temperature from an onboard or 1-Wire sensor |
| `humidity` | Number:Dimensionless | Relative humidity |
| `pressure` | Number:Pressure | Atmospheric pressure |
| `gas` | Number:Dimensionless | Gas sensor value |
| `adc` | Number | Analog input value |
| `at` | Number:Temperature | Temperature alarm value |
| `tget` | Number:Temperature | Internal controller temperature |
| `i2c`, `i2cpar`, `i2craw`, `i2cdisplay` | Number, Number, String, String | I2C sensor value, parameter, raw data, and display text |
| `par0`, `par1`, `par2`, `other` | Number | Additional sensor parameters |
| `ib` | Trigger | iButton event |
| `wiegand` | String | Wiegand-26 input value |
| `smsphone`, `smstext` | String | SMS notification phone number and text |
| `extin`, `extout`, `extpwm`, `a`, `b` | Switch, Switch, Number, Switch, Switch | Extender and expansion board inputs, outputs, and PWM channels |
| `line1`, `line2` | String | LCD text lines |
| `direction` | Trigger | Encoder rotation event |
| `button`, `encoderdigits`, `groupswitch` | Switch, Number, Switch | Encoder button, encoder value, and group switch state |
| `smooth_time` | Number | Smoothing interval for sensor values |

### RS-485 Channels

An `rs485` thing provides channel groups `line1` through `line6` and `cmn`.
Which groups contain values depends on the selected device type.

| Channel Group | Channels |
|---------------|----------|
| `line1` ... `line6` | `current`, `activepower`, `actnrg`, `reactnrg`, `apparentpower`, `reactivepower`, `powerfactor`, `phaseangle` |
| `cmn` | `voltage`, `frequency`, `importactnrg`, `exportactnrg`, `importreactnrg`, `exportreactnrg`, `totalsyspwrdmd`, `maxtotalsyspwrdmd`, `importsyspwrdmd`, `maximportsyspwrdmd`, `exportsyspwrdmd`, `maxexportsyspwrdmd`, `currentdmd`, `maxcurrentdmd`, `totalactnrg`, `totalreactnrg`, `opermode`, `fanmode`, `mideatemperature`, `windsegment`, `windangle` |

The channel item types are defined by the corresponding channel types in `OH-INF/thing/channels-description.xml`.
In particular, `voltage`, `current`, `activepower`, and `frequency` use openHAB quantity types where available.

## Full Example

### Things

```java
Bridge megad:device:home "MegaD Controller" [ hostname="192.168.1.10", password="sec", ping=true, timeout=300, failLimit=3, setup=true ] {
    Thing port relay "Relay" [ port=5, refresh=30 ]
    Thing port temperature "Temperature" [ port=0, refresh=30 ]
    Thing rgb strip "RGB Strip" [ red="6", green="7", blue="8", refresh=30 ]
    Thing rs485 meter "Electricity Meter" [ type="sdm120", address="01", refresh=30 ]
}
```

### Items

```java
Switch Relay "Relay" { channel="megad:port:home:relay:out" }
Number:Temperature Temperature "Temperature" { channel="megad:port:home:temperature:temp" }
Color Strip "RGB Strip" { channel="megad:rgb:home:strip:rgbcolor" }
Number:ElectricPotential Voltage "Voltage" { channel="megad:rs485:home:meter:cmn#voltage" }
Number:ElectricCurrent CurrentL1 "Current L1" { channel="megad:rs485:home:meter:line1#current" }
```

## Troubleshooting

- Verify that the controller is reachable from openHAB at `http://<hostname>/<password>/`.
- Check that the controller sends callbacks to `http://<openhab-host>:<port>/megad`. With `setup=true`, the binding attempts to configure this automatically.
- Use a numeric IP address for `hostname`; incoming callbacks are matched to the controller by the request source address.
- Set `refresh=0` on a thing to disable periodic polling while keeping event-driven updates and commands available.
- Enable debug logging for `org.openhab.binding.megad` to inspect HTTP requests, callback routing, and discovered ports.
